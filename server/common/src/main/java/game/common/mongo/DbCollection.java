package game.common.mongo;

import com.mongodb.MongoCommandException;
import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import com.mongodb.client.result.UpdateResult;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.bson.BsonDocument;
import org.bson.conversions.Bson;

/*
 功能：泛型同步 MongoDB 集合封装，提供类型安全 CRUD、原子条件更新与防重复并发建档能力。
 */
public final class DbCollection<Id, Data extends DbDocument<Id>> {
    private final MongoCollection<Data> mongoCollection;

    public DbCollection(MongoCollection<Data> mongoCollection) {
        this.mongoCollection = mongoCollection;
    }

    public Data findOne(Id id) {
        return mongoCollection.find(Filters.eq("_id", id)).first();
    }

    public boolean setOnce(Id id, String fieldName, Object value) {
        Bson filter = Filters.eq("_id", id);
        UpdateResult upsertResult = null;
        try {
            upsertResult = mongoCollection.updateOne(
                    filter,
                    Updates.setOnInsert(fieldName, value),
                    new UpdateOptions().upsert(true)
            );
        } catch (MongoException mongoException) {
            if (mongoException.getCode() != 11000) {
                throw mongoException;
            }
        }
        if (upsertResult != null && upsertResult.getUpsertedId() != null) {
            return true;
        }
        UpdateResult updateResult = mongoCollection.updateOne(
                Filters.and(filter, eqOrNull(fieldName, null)),
                Updates.set(fieldName, value)
        );
        return updateResult.getModifiedCount() > 0L;
    }

    public long inc(Id id, String mapFieldName, String key, long delta) {
        String fullFieldName = mapFieldName + "." + key;
        FindOneAndUpdateOptions options = new FindOneAndUpdateOptions()
                .upsert(true)
                .returnDocument(ReturnDocument.AFTER)
                .projection(Projections.include(fullFieldName));
        BsonDocument updatedDocument;
        try {
            updatedDocument = mongoCollection.withDocumentClass(BsonDocument.class)
                    .findOneAndUpdate(Filters.eq("_id", id), Updates.inc(fullFieldName, delta), options);
        } catch (MongoException mongoException) {
            if (mongoException.getCode() == 11000) {
                updatedDocument = mongoCollection.withDocumentClass(BsonDocument.class)
                        .findOneAndUpdate(Filters.eq("_id", id), Updates.inc(fullFieldName, delta), options);
            } else {
                throw mongoException;
            }
        }
        if (updatedDocument == null) {
            throw new IllegalStateException("原子递增返回空文档: id=" + id + ", field=" + fullFieldName);
        }
        return updatedDocument.getDocument(mapFieldName).getInt64(key).getValue();
    }

    public Data findFirst(Bson filter) {
        return mongoCollection.find(filter).first();
    }

    public List<Data> findSorted(Bson filter, Bson sort, Bson projection) {
        return mongoCollection.find(filter).sort(sort).projection(projection).into(new ArrayList<>());
    }

    public List<Data> findSortedLimit(Bson filter, Bson sort, int limit) {
        return mongoCollection.find(filter).sort(sort).limit(limit).into(new ArrayList<>());
    }

    public List<Data> findMany(Bson filter) {
        return mongoCollection.find(filter).into(new ArrayList<>());
    }

    public List<Data> findAll() {
        return mongoCollection.find().into(new ArrayList<>());
    }

    public List<Data> findManyByIds(Collection<Id> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return mongoCollection.find(Filters.in("_id", ids)).into(new ArrayList<>());
    }

    public long deleteMany(Bson filter) {
        return mongoCollection.deleteMany(filter).getDeletedCount();
    }

    public boolean insert(Data data) {
        try {
            mongoCollection.insertOne(data);
            return true;
        } catch (MongoException mongoException) {
            if (mongoException.getCode() == 11000) {
                return false;
            }
            throw mongoException;
        }
    }

    public boolean replace(Data data) {
        return mongoCollection.replaceOne(
                Filters.eq("_id", data.getId()),
                data,
                new ReplaceOptions().upsert(true)
        ).wasAcknowledged();
    }

    public boolean replaceOne(String field1, Object expectedValue1, String field2, Object expectedValue2, Data data) {
        Bson filter = Filters.and(
                Filters.eq("_id", data.getId()),
                eqOrNull(field1, expectedValue1),
                eqOrNull(field2, expectedValue2)
        );
        return mongoCollection.replaceOne(filter, data, new ReplaceOptions().upsert(false)).getMatchedCount() > 0L;
    }

    public boolean delete(Id id) {
        return mongoCollection.deleteOne(Filters.eq("_id", id)).getDeletedCount() > 0L;
    }

    public Data findOneNullAndUpdate(
            Id id,
            String field1,
            Object expectedValue1,
            Object newValue1,
            String field2,
            Object newValue2
    ) {
        Bson filter = Filters.and(
                Filters.eq("_id", id),
                Filters.or(
                        Filters.eq(field1, expectedValue1),
                        Filters.eq(field1, null),
                        Filters.exists(field1, false)
                )
        );
        Bson update = Updates.combine(
                Updates.set(field1, newValue1),
                Updates.set(field2, newValue2)
        );
        return mongoCollection.findOneAndUpdate(
                filter,
                update,
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER).upsert(false)
        );
    }

    public Data findOneAndUpdate(
            Id id,
            String field1,
            Object expectedValue1,
            Object newValue1,
            String field2,
            Object expectedValue2,
            Object newValue2
    ) {
        Bson filter = Filters.and(
                Filters.eq("_id", id),
                eqOrNull(field1, expectedValue1),
                eqOrNull(field2, expectedValue2)
        );
        List<Bson> updates = new ArrayList<>(2);
        if (newValue1 == null) {
            updates.add(Updates.unset(field1));
        } else {
            updates.add(Updates.set(field1, newValue1));
        }
        if (newValue2 == null) {
            updates.add(Updates.unset(field2));
        } else {
            updates.add(Updates.set(field2, newValue2));
        }
        return mongoCollection.findOneAndUpdate(
                filter,
                Updates.combine(updates),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER).upsert(false)
        );
    }

    public void createIndex(String fieldName) {
        mongoCollection.createIndex(Indexes.ascending(fieldName));
    }

    public void createIndex(Bson indexKeys) {
        mongoCollection.createIndex(indexKeys);
    }

    public void createIndex(Bson indexKeys, IndexOptions options) {
        mongoCollection.createIndex(indexKeys, options);
    }

    private static Bson eqOrNull(String fieldName, Object value) {
        if (value == null) {
            return Filters.or(
                    Filters.eq(fieldName, null),
                    Filters.exists(fieldName, false)
            );
        }
        return Filters.eq(fieldName, value);
    }

    public static <Id, Data extends DbDocument<Id>> DbCollection<Id, Data> create(
            MongoDatabase database,
            Class<Data> documentClass
    ) {
        String simpleName = documentClass.getSimpleName();
        String collectionName = simpleName.startsWith("Db") ? simpleName.substring(2) : simpleName;
        return create(database, documentClass, collectionName);
    }

    public static <Id, Data extends DbDocument<Id>> DbCollection<Id, Data> create(
            MongoDatabase database,
            Class<Data> documentClass,
            String collectionName
    ) {
        try {
            database.createCollection(collectionName);
        } catch (MongoCommandException mongoCommandException) {
            // MongoDB 5.0 集合已存在返回 NamespaceExists (48)
            if (mongoCommandException.getErrorCode() != 48) {
                throw mongoCommandException;
            }
        }
        return new DbCollection<>(database.getCollection(collectionName, documentClass));
    }
}
