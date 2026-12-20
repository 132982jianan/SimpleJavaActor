package game.common.mongo.codec;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.bson.BsonReader;
import org.bson.BsonType;
import org.bson.BsonWriter;
import org.bson.codecs.Codec;
import org.bson.codecs.DecoderContext;
import org.bson.codecs.EncoderContext;

/*
 功能：java.time.LocalDate 与 MongoDB BSON DateTime（UTC 零点）双向编解码器。
 */
public final class LocalDateCodec implements Codec<LocalDate> {
    @Override
    public LocalDate decode(BsonReader reader, DecoderContext decoderContext) {
        BsonType type = reader.getCurrentBsonType();
        if (type == BsonType.DATE_TIME) {
            return Instant.ofEpochMilli(reader.readDateTime()).atZone(ZoneOffset.UTC).toLocalDate();
        }
        if (type == BsonType.STRING) {
            return LocalDate.parse(reader.readString());
        }
        reader.skipValue();
        return null;
    }

    @Override
    public void encode(BsonWriter writer, LocalDate value, EncoderContext encoderContext) {
        long utcMidnightMillis = value.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
        writer.writeDateTime(utcMidnightMillis);
    }

    @Override
    public Class<LocalDate> getEncoderClass() {
        return LocalDate.class;
    }
}
