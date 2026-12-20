package game.common.mongo.codec;

import java.time.Instant;
import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;

/*
 功能：java.time.Instant 与 MongoDB BSON DateTime 的双向编解码器。
 */
public final class InstantCodec implements Codec<Instant> {
    @Override
    public Instant decode(BsonReader reader, DecoderContext decoderContext) {
        BsonType type = reader.getCurrentBsonType();
        if (type == BsonType.DATE_TIME) {
            return Instant.ofEpochMilli(reader.readDateTime());
        }
        if (type == BsonType.INT64) {
            return Instant.ofEpochMilli(reader.readInt64());
        }
        if (type == BsonType.STRING) {
            return Instant.parse(reader.readString());
        }
        reader.skipValue();
        return null;
    }

    @Override
    public void encode(BsonWriter writer, Instant value, EncoderContext encoderContext) {
        writer.writeDateTime(value.toEpochMilli());
    }

    @Override
    public Class<Instant> getEncoderClass() {
        return Instant.class;
    }
}
