package com.ucasoft.android.xml.decoder

import android.content.res.Resources
import android.content.res.XmlResourceParser
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.AbstractDecoder
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer
import org.xmlpull.v1.XmlPullParser

inline fun <reified T> Resources.getXmlDecode(id: Int): T =
    getXmlDecode(id, serializer<T>())

fun <T> Resources.getXmlDecode(id: Int, serializer: KSerializer<T>): T =
    getXml(id).use { parser -> AndroidXmlDecoder(parser).decode(serializer) }

class AndroidXmlDecoder(private val parser: XmlResourceParser) {

    fun <T> decode(deserializer: DeserializationStrategy<T>): T {
        while (parser.eventType != XmlPullParser.START_TAG) {
            if (parser.next() == XmlPullParser.END_DOCUMENT) {
                throw SerializationException("XML contains no root element")
            }
        }
        return XmlValueDecoder(readElement()).decodeSerializableValue(deserializer)
    }

    private fun readElement(): XmlElement {
        fun currentElement() = XmlElement(
            attributes = buildMap {
                for (i in 0 until parser.attributeCount) {
                    put(parser.getAttributeName(i), parser.getAttributeValue(i))
                }
            }
        )

        val root = currentElement()
        val elements = java.util.ArrayDeque<XmlElement>().apply { addLast(root) }
        while (parser.next() != XmlPullParser.END_DOCUMENT) {
            when (parser.eventType) {
                XmlPullParser.START_TAG -> currentElement().also { child ->
                    val parent = elements.peekLast()
                        ?: throw SerializationException("Unexpected XML start tag")
                    parent.children.getOrPut(parser.name) { mutableListOf() }.add(child)
                    elements.addLast(child)
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> elements.peekLast()?.let { current ->
                    current.text += parser.text
                }
                XmlPullParser.END_TAG -> {
                    elements.removeLast()
                    if (elements.isEmpty()) return root
                }
            }
        }
        return root
    }
}

private data class XmlElement(
    val attributes: Map<String, String> = emptyMap(),
    val children: MutableMap<String, MutableList<XmlElement>> = linkedMapOf(),
    var text: String = "",
)

@OptIn(ExperimentalSerializationApi::class)
private class XmlValueDecoder(
    private val element: XmlElement,
) : AbstractDecoder() {
    override val serializersModule: SerializersModule = EmptySerializersModule()

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder {
        return XmlCompositeDecoder(element)
    }

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int = CompositeDecoder.DECODE_DONE

    override fun decodeString(): String = element.text.trim()

    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int {
        val value = decodeString()
        val index = enumDescriptor.getElementIndex(value)
        if (index == CompositeDecoder.UNKNOWN_NAME) {
            throw SerializationException("Unknown enum value '$value' for ${enumDescriptor.serialName}")
        }
        return index
    }
}

@OptIn(ExperimentalSerializationApi::class)
private class XmlCompositeDecoder(
    private val element: XmlElement,
) : AbstractDecoder() {
    override val serializersModule: SerializersModule = EmptySerializersModule()

    private var nextElementIndex = 0
    private var currentValue: XmlElement? = null

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder = this

    override fun decodeSequentially(): Boolean = false

    override fun decodeCollectionSize(descriptor: SerialDescriptor): Int = collectionValues().size

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        if (descriptor.kind == StructureKind.LIST) {
            val values = collectionValues()
            return if (nextElementIndex < values.size) {
                currentValue = values[nextElementIndex]
                nextElementIndex++
            } else CompositeDecoder.DECODE_DONE
        }

        while (nextElementIndex < descriptor.elementsCount) {
            val index = nextElementIndex++
            val name = descriptor.getElementName(index)
            val child = findChild(name)
            val attribute = findAttribute(name)
            if (child != null || attribute != null) {
                currentValue = child ?: XmlElement(text = attribute!!)
                return index
            }
        }
        return CompositeDecoder.DECODE_DONE
    }

    override fun <T> decodeSerializableElement(
        descriptor: SerialDescriptor,
        index: Int,
        deserializer: DeserializationStrategy<T>,
        previousValue: T?,
    ): T {
        val value = elementAt(descriptor, index)
            ?: throw SerializationException("Missing XML value for ${descriptor.getElementName(index)}")
        return XmlValueDecoder(value).decodeSerializableValue(deserializer)
    }

    override fun <T> decodeSerializableValue(
        deserializer: DeserializationStrategy<T>,
        previousValue: T?,
    ): T {
        val value = currentValue ?: return super.decodeSerializableValue(deserializer, previousValue)
        return XmlValueDecoder(value).decodeSerializableValue(deserializer, previousValue)
    }

    override fun decodeString(): String = currentValue?.text?.trim() ?: element.text.trim()

    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int {
        val value = decodeString()
        val index = enumDescriptor.getElementIndex(value)
        if (index == CompositeDecoder.UNKNOWN_NAME) {
            throw SerializationException("Unknown enum value '$value' for ${enumDescriptor.serialName}")
        }
        return index
    }

    private fun collectionValues(): List<XmlElement> {
        val children = element.children.values.flatten()
        if (children.isNotEmpty()) return children

        // A list-valued XML attribute represents one item.
        val attribute = element.text.takeIf { it.isNotBlank() }
            ?: element.attributes.values.firstOrNull()
        return attribute?.let { listOf(XmlElement(text = it)) } ?: emptyList()
    }

    private fun elementAt(descriptor: SerialDescriptor, index: Int): XmlElement? =
        if (descriptor.kind == StructureKind.LIST) {
            collectionValues().getOrNull(index)
        } else {
            val name = descriptor.getElementName(index)
            findChild(name) ?: findAttribute(name)?.let { XmlElement(text = it) }
        }

    private fun findChild(name: String): XmlElement? =
        element.children.entries.firstOrNull { sameName(it.key, name) }?.value?.firstOrNull()

    private fun findAttribute(name: String): String? =
        element.attributes.entries.firstOrNull { sameName(it.key, name) }?.value

    private fun sameName(xmlName: String, propertyName: String): Boolean {
        val xmlKey = xmlName.substringAfterLast(':').filter(Char::isLetterOrDigit).lowercase()
        val propertyKey = propertyName.filter(Char::isLetterOrDigit).lowercase()
        return xmlKey == propertyKey
    }
}
