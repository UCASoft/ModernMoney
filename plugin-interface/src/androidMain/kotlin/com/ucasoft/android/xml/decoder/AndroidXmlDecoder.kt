package com.ucasoft.android.xml.decoder

import android.content.res.Resources
import android.content.res.XmlResourceParser
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.AbstractDecoder
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer
import org.xmlpull.v1.XmlPullParser

inline fun <reified T> Resources.getXmlDecode(id: Int): T {
    return getXml(id).use { parser ->
        AndroidXmlDecoder(parser).decode<T>()
    }
}

class AndroidXmlDecoder(
    private val parser: XmlResourceParser
) {
    inline fun <reified T> decode(): T =
        decode(serializer<T>())

    fun <T> decode(deserializer: DeserializationStrategy<T>): T {
        while (parser.eventType != XmlPullParser.START_TAG) {
            if (parser.next() == XmlPullParser.END_DOCUMENT) {
                throw SerializationException("XML contains no root element")
            }
        }

        return AttributesDecoder(parser)
            .decodeSerializableValue(deserializer)
    }
}

@OptIn(ExperimentalSerializationApi::class)
private class AttributesDecoder(
    parser: XmlResourceParser
): AbstractDecoder() {

    override val serializersModule: SerializersModule =
        EmptySerializersModule()

    private val attributes: List<Attribute> =
        buildList {
            for (i in 0 until parser.attributeCount) {
                add(
                    Attribute(
                        index = -1,
                        name = parser.getAttributeName(i),
                        value = parser.getAttributeValue(i),
                    )
                )
            }
        }

    private var structureStarted = false
    private var descriptor: SerialDescriptor? = null
    private val consumed = LinkedHashSet<Int>()
    private var currentValue: String? = null

    override fun beginStructure(
        descriptor: SerialDescriptor,
    ): CompositeDecoder {
        if (structureStarted) {
            throw SerializationException(
                "Nested structures are not supported: ${descriptor.serialName}"
            )
        }

        structureStarted = true
        this.descriptor = descriptor
        return this
    }

    override fun decodeElementIndex(
        descriptor: SerialDescriptor,
    ): Int {
        for ((_, name, value) in attributes) {
            val index = descriptor.getElementIndex(name)

            if (index != CompositeDecoder.UNKNOWN_NAME &&
                consumed.add(index)
            ) {
                currentValue = value
                return index
            }
        }

        currentValue = null
        return CompositeDecoder.DECODE_DONE
    }

    override fun decodeString(): String =
        currentValue
            ?: throw SerializationException("Missing XML attribute value")

    override fun decodeEnum(
        enumDescriptor: SerialDescriptor,
    ): Int {
        val value = decodeString()
        val index = enumDescriptor.getElementIndex(value)

        if (index == CompositeDecoder.UNKNOWN_NAME) {
            throw SerializationException(
                "Unknown enum value '$value' for ${enumDescriptor.serialName}"
            )
        }

        return index
    }

    private data class Attribute(
        val index: Int,
        val name: String,
        val value: String,
    )
}