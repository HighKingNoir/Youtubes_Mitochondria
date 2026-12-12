package com.athena.Services;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.core.BulkOperations;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.AggregationUpdate;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MongoDBService {
    private final MongoTemplate mongoTemplate;
    private final MongoConverter mongoConverter;

    public boolean exists(Query query, Class<?> entityClass){
        return mongoTemplate.exists(query, entityClass);
    }

    public <T> T findModifyAndReturnNew(Query query, Update update, Class<T> entityClass){
        return mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().returnNew(true),
                entityClass
        );
    }

    public Collection<?> insertAll(Collection<?> objectsToSave){
        return mongoTemplate.insertAll(objectsToSave);
    }

    public <T> T findModifyUpsertAndReturnNew(Query query, Update update, Class<T> entityClass){
        return mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                entityClass
        );
    }

    public <T> T findAndModify(Query query, Update update, Class<T> entityClass){
        return mongoTemplate.findAndModify(
                query,
                update,
                FindAndModifyOptions.options().upsert(true),
                entityClass
        );
    }

    public <T> List<T> find(Query query, Class<T> entityClass){
        return mongoTemplate.find(query, entityClass);
    }

    public <T> List<T> findAll(Class<T> entityClass){
        return mongoTemplate.findAll(entityClass);
    }

    public <T> T findOne(Query query, Class<T> entityClass){
        return mongoTemplate.findOne(query, entityClass);
    }

    public <T> Optional<T> findOptional(Query query, Class<T> entityClass) {
        return Optional.ofNullable(mongoTemplate.findOne(query, entityClass));
    }

    public <T> BulkOperations bulkOps(BulkOperations.BulkMode mode, Class<T> entityClass) {
        return mongoTemplate.bulkOps(mode, entityClass);
    }

    public <O> AggregationResults<O> aggregate(Aggregation aggregation, Class<?> inputClass, Class<O> outputClass){
        return mongoTemplate.aggregate(aggregation, inputClass, outputClass);
    }

    public Long count(Query query, Class<?> entityClass){
        return mongoTemplate.count(query, entityClass);
    }

    public UpdateResult upsert(Query query, Update update, Class<?> entityClass){
        return mongoTemplate.upsert(
                query,
                update,
                entityClass
        );
    }

    public UpdateResult updateFirst(Query query, Update update, Class<?> entityClass){
        return mongoTemplate.updateFirst(
                query,
                update,
                entityClass
        );
    }

    public UpdateResult updateFirst(Query query, AggregationUpdate update, Class<?> entityClass){
        return mongoTemplate.updateFirst(
                query,
                update,
                entityClass
        );
    }

    public UpdateResult updateMulti(Query query, Update update, Class<?> entityClass){
        return mongoTemplate.updateMulti(
                query,
                update,
                entityClass
        );
    }

    public void save(Object entity){ mongoTemplate.save(entity); }

    public void insert(Object entity){
        mongoTemplate.insert(entity);
    }

    public DeleteResult delete(Object entity){ return mongoTemplate.remove(entity); }

    public <T> void deleteAllById(List<String> ids, Class<T> entityClass) {
        Query query = new Query(Criteria.where("_id").in(ids));
        mongoTemplate.remove(query, entityClass);
    }

    public void deleteById(String id, Class<?> entityClass){
        Query query = new Query(Criteria.where("_id").is(id));
        mongoTemplate.remove(query, entityClass);
    }

    public DeleteResult remove(Query query, Class<?> entityClass){
        return mongoTemplate.remove(query, entityClass);
    }

    public <T> T convertDocument(Class<T> entityClass, Document document) {
        return mongoConverter.read(entityClass, document);
    }

    public String getCollectionName(Class<?> entityClass){
        return mongoTemplate.getCollectionName(entityClass);
    }

    public MongoCollection<Document> getCollection(String collectionName){
        return mongoTemplate.getCollection(collectionName);
    }
}
