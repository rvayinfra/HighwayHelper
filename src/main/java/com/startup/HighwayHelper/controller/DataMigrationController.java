//package com.startup.HighwayHelper.controller;
//
//import org.bson.Document;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//import com.mongodb.client.FindIterable;
//import com.mongodb.client.MongoClient;
//import com.mongodb.client.MongoClients;
//import com.mongodb.client.MongoCollection;
//import com.mongodb.client.MongoDatabase;
//
//@RestController
//public class DataMigrationController {
//
//	
//	@PostMapping("/migrate")
//    public String migrateDatabase() {
//	        try (
//	            MongoClient sourceClient = MongoClients.create("mongodb+srv://rvay:yv00nammL4KssFdW@rvaylabs-cluster.kgdf5ma.mongodb.net/");
//	            MongoClient targetClient = MongoClients.create("mongodb+srv://rvayinfra:o0tRteyLcdzf1PWb@cluster0.6igvuwt.mongodb.net/")
//	        ) {
//	            MongoDatabase sourceDb = sourceClient.getDatabase("HighwayHelper");
//	            MongoDatabase targetDb = targetClient.getDatabase("HighwayHelper");
//
//	            for (String collectionName : sourceDb.listCollectionNames()) {
//	                MongoCollection<Document> sourceCollection = sourceDb.getCollection(collectionName);
//	                MongoCollection<Document> targetCollection = targetDb.getCollection(collectionName);
//
//	                // Optional: Drop target collection if exists
//	                targetCollection.drop();
//
//	                // Copy all documents
//	                FindIterable<Document> documents = sourceCollection.find();
//	                for (Document doc : documents) {
//	                    targetCollection.insertOne(doc);
//	                }
//	            }
//
//	            return "Migration successful";
//	        } catch (Exception e) {
//	            e.printStackTrace();
//	            return "Migration failed: " + e.getMessage();
//	        }
//    }
//}
