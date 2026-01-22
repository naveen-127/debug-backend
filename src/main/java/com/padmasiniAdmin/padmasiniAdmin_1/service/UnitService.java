package com.padmasiniAdmin.padmasiniAdmin_1.service;

import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.mongodb.client.MongoClient;
import com.padmasiniAdmin.padmasiniAdmin_1.model.Unit;
import com.padmasiniAdmin.padmasiniAdmin_1.model.UnitRequest;
import com.padmasiniAdmin.padmasiniAdmin_1.model.WrapperUnit;
import com.padmasiniAdmin.padmasiniAdmin_1.model.WrapperUnitRequest;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

@Service
public class UnitService {

    @Autowired
    private MongoClient mongoClient;

    private final Region region = Region.AP_SOUTH_1;
    private final String bucketName = "trilokinnovations-test-admin";

    // =============================
    // 🔹 Mongo Helper
    // =============================
    public MongoTemplate getTemplate(String dbName) {
        return new MongoTemplate(mongoClient, dbName);
    }

    // =============================
    // 🔹 Head Unit CRUD - COMPLETELY FIXED
    // =============================
    public boolean addNewHeadUnit(WrapperUnitRequest request) {
        String unitName = request.getUnit().getUnitName();
        String dbName = request.getDbname();
        String collectionName = request.getSubjectName();
        String standard = request.getUnit().getStandard();
        
        System.out.println("📥 Add head unit request:");
        System.out.println("  - Unit Name: " + unitName);
        System.out.println("  - DB Name: " + dbName);
        System.out.println("  - Collection: " + collectionName);
        System.out.println("  - Standard: " + standard);
        
        // Define subjects that don't require standard
        List<String> subjectsWithoutStandard = Arrays.asList("NEET Previous Questions", "Formulas");
        
        // ✅ FIX: Decode URL-encoded collection name
        String decodedCollectionName;
        try {
            decodedCollectionName = java.net.URLDecoder.decode(collectionName, "UTF-8");
            System.out.println("  - Decoded Collection: " + decodedCollectionName);
        } catch (java.io.UnsupportedEncodingException e) {
            decodedCollectionName = collectionName;
            System.out.println("  - Could not decode collection name, using as-is");
        }
        
        MongoTemplate mongoTemplate = getTemplate(dbName);
        
        // Check if unit already exists with proper query
        boolean exists = false;
        Query checkQuery;
        
        // ✅ FIX: Check if this is a special subject WITHOUT standard
        boolean isSubjectWithoutStandard = subjectsWithoutStandard.contains(decodedCollectionName);
        
        if (isSubjectWithoutStandard) {
            // For subjects without standard, check only by unitName
            checkQuery = new Query(Criteria.where("unitName").is(unitName));
            System.out.println("ℹ️ Checking for existing unit in subject without standard: " + decodedCollectionName);
        } else {
            // For other subjects, check by both unitName and standard
            checkQuery = new Query(Criteria.where("unitName").is(unitName)
                    .and("standard").is(standard));
            System.out.println("ℹ️ Checking for existing unit with standard: " + standard);
        }
        
        // ✅ FIX: Use the original collectionName for MongoDB operations
        exists = mongoTemplate.exists(checkQuery, UnitRequest.class, collectionName);
        
        if (!exists) {
            // ✅ IMPORTANT: Create a NEW UnitRequest object with proper structure
            UnitRequest newHeadUnit = createProperHeadUnit(unitName, standard, isSubjectWithoutStandard);
            
            // Save the new head unit
            mongoTemplate.save(newHeadUnit, collectionName);
            System.out.println("✅ Head unit saved successfully with ID: " + newHeadUnit.getId());
            return true;
        }
        
        System.out.println("⚠️ Head unit already exists");
        return false;
    }
    // Helper method to create a proper head unit
  

    public boolean deleteHeadUnit(WrapperUnitRequest request) {
        String unitName = request.getUnit().getUnitName();
        String dbName = request.getDbname();
        String collectionName = request.getSubjectName();
        String standard = request.getUnit().getStandard();
        
        System.out.println("🗑️ Delete head unit request:");
        System.out.println("  - Unit Name: " + unitName);
        System.out.println("  - DB Name: " + dbName);
        System.out.println("  - Collection: " + collectionName);
        System.out.println("  - Standard: " + standard);
        
        // Define subjects that don't require standard
        List<String> subjectsWithoutStandard = Arrays.asList("NEET Previous Questions", "Formulas");
        
        // ✅ FIX: Decode collection name
        String decodedCollectionName;
        try {
            decodedCollectionName = java.net.URLDecoder.decode(collectionName, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            decodedCollectionName = collectionName;
        }
        
        // Prepare query based on whether standard is required
        Query query;
        if (subjectsWithoutStandard.contains(decodedCollectionName)) {
            // For subjects without standard, delete only by unitName
            query = new Query(Criteria.where("unitName").is(unitName));
            System.out.println("ℹ️ Deleting unit for subject without standard: " + decodedCollectionName);
        } else {
            // For other subjects, delete by both unitName and standard
            query = new Query(Criteria.where("unitName").is(unitName)
                             .and("standard").is(standard));
            System.out.println("ℹ️ Deleting unit with standard: " + standard);
        }
        
        MongoTemplate mongoTemplate = getTemplate(dbName);
        boolean exists = mongoTemplate.exists(query, UnitRequest.class, collectionName);
        
        if (exists) {
            mongoTemplate.remove(query, UnitRequest.class, collectionName);
            System.out.println("🗑️ Head unit deleted successfully");
            return true;
        }
        
        System.out.println("⚠️ Head unit not found");
        return false;
    }

    public boolean updateHeadUnitName(WrapperUnitRequest request, String newUnitName) {
        String oldUnitName = request.getUnit().getUnitName();
        String dbName = request.getDbname();
        String collectionName = request.getSubjectName();
        String standard = request.getUnit().getStandard();
        
        System.out.println("✏️ Update head unit request:");
        System.out.println("  - Old Unit Name: " + oldUnitName);
        System.out.println("  - New Unit Name: " + newUnitName);
        System.out.println("  - DB Name: " + dbName);
        System.out.println("  - Collection: " + collectionName);
        System.out.println("  - Standard: " + standard);
        
        // Define subjects that don't require standard
        List<String> subjectsWithoutStandard = Arrays.asList("NEET Previous Questions", "Formulas");
        
        // ✅ FIX: Decode collection name
        String decodedCollectionName;
        try {
            decodedCollectionName = java.net.URLDecoder.decode(collectionName, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            decodedCollectionName = collectionName;
        }
        
        // Prepare query based on whether standard is required
        Query query;
        if (subjectsWithoutStandard.contains(decodedCollectionName)) {
            // For subjects without standard, find by unitName only
            query = new Query(Criteria.where("unitName").is(oldUnitName));
            System.out.println("ℹ️ Updating unit for subject without standard: " + decodedCollectionName);
        } else {
            // For other subjects, find by both unitName and standard
            query = new Query(Criteria.where("unitName").is(oldUnitName)
                             .and("standard").is(standard));
            System.out.println("ℹ️ Updating unit with standard: " + standard);
        }
        
        MongoTemplate mongoTemplate = getTemplate(dbName);
        UnitRequest existingUnit = mongoTemplate.findOne(query, UnitRequest.class, collectionName);
        
        if (existingUnit != null) {
            Update update = new Update().set("unitName", newUnitName);
            mongoTemplate.updateFirst(query, update, UnitRequest.class, collectionName);
            System.out.println("✏️ Head unit renamed successfully");
            return true;
        }
        
        System.out.println("❌ Head unit not found");
        return false;
    }

    public List<UnitRequest> getAllUnit(String dbName, String subjectName, String standard) {
        MongoTemplate mongoTemplate = getTemplate(dbName);
        Query query = new Query(Criteria.where("standard").is(standard));
        List<UnitRequest> units = mongoTemplate.find(query, UnitRequest.class, subjectName);
        
        // Ensure all units have proper structure
        if (units != null) {
            for (UnitRequest unit : units) {
                ensureUnitStructure(unit);
            }
        }
        
        System.out.println("🔍 Found " + (units != null ? units.size() : 0) + 
                          " units for " + subjectName + " with standard: " + standard);
        
        return units != null ? units : new ArrayList<>();
    }
    
    public List<UnitRequest> getAllUnitWithoutStandard(String dbName, String subjectName) {
        MongoTemplate mongoTemplate = getTemplate(dbName);
        
        // Define subjects that don't require standard
        List<String> subjectsWithoutStandard = Arrays.asList("NEET Previous Questions", "Formulas");
        
        // ✅ FIX: Decode subject name if needed
        String decodedSubjectName;
        try {
            decodedSubjectName = java.net.URLDecoder.decode(subjectName, "UTF-8");
        } catch (java.io.UnsupportedEncodingException e) {
            decodedSubjectName = subjectName;
        }
        
        System.out.println("🔍 getAllUnitWithoutStandard called for: " + decodedSubjectName);
        
        if (subjectsWithoutStandard.contains(decodedSubjectName)) {
            // For subjects without standard, get all units regardless of standard field
            Query query = new Query();
            List<UnitRequest> units = mongoTemplate.find(query, UnitRequest.class, subjectName);
            
            System.out.println("🔍 Found " + (units != null ? units.size() : 0) + 
                              " units for " + subjectName + " (no standard filter)");
            
            // Ensure all units have proper structure
            if (units != null) {
                for (UnitRequest unit : units) {
                    ensureUnitStructure(unit);
                }
            }
            
            return units != null ? units : new ArrayList<>();
        } else {
            // For other subjects, you might want to handle this differently
            // or return an empty list with a warning
            System.out.println("⚠️ Warning: getAllUnitWithoutStandard called for subject that requires standard: " + decodedSubjectName);
            return new ArrayList<>();
        }
    }
    
    // Helper method to ensure unit has proper structure
 // Helper method to create a proper head unit
    private UnitRequest createProperHeadUnit(String unitName, String standard, boolean isSubjectWithoutStandard) {
        UnitRequest unit = new UnitRequest();
        unit.setId(new ObjectId().toString());
        unit.setUnitName(unitName);
        
        if (isSubjectWithoutStandard) {
            // For subjects without standard
            unit.setStandard(null);
            unit.setIsLesson(true); // ✅ Set isLesson to true
            System.out.println("ℹ️ Creating head unit for subject without standard");
        } else {
            // For subjects with standard
            unit.setStandard(standard);
            unit.setIsLesson(true); // ✅ Set isLesson to true
            System.out.println("ℹ️ Creating head unit with standard: " + standard);
        }
        
        // Initialize all arrays to empty
        unit.setUnits(new ArrayList<>());
        unit.setExplanation("");
        unit.setImageUrls(new ArrayList<>());
        unit.setAudioFileId(new ArrayList<>());
        unit.setTags(new ArrayList<>());
        unit.setAiVideoUrl("");
        
        System.out.println("✅ Created proper head unit structure with isLesson: true");
        return unit;
    }

    // Helper method to ensure unit has proper structure
    private void ensureUnitStructure(UnitRequest unit) {
        if (unit == null) return;
        
        System.out.println("🔧 Ensuring structure for unit: " + unit.getUnitName());
        
        if (unit.getUnits() == null) {
            unit.setUnits(new ArrayList<>());
            System.out.println("  - Initialized units array");
        }
        if (unit.getImageUrls() == null) {
            unit.setImageUrls(new ArrayList<>());
            System.out.println("  - Initialized imageUrls array");
        }
        if (unit.getAudioFileId() == null) {
            unit.setAudioFileId(new ArrayList<>());
            System.out.println("  - Initialized audioFileId array");
        }
        if (unit.getTags() == null) {
            unit.setTags(new ArrayList<>());
            System.out.println("  - Initialized tags array");
        }
        if (unit.getIsLesson() == null) {
            // Default to true for head units
            unit.setIsLesson(true);
            System.out.println("  - Set isLesson to true");
        }
        if (unit.getExplanation() == null) {
            unit.setExplanation("");
            System.out.println("  - Initialized explanation");
        }
        if (unit.getAiVideoUrl() == null) {
            unit.setAiVideoUrl("");
            System.out.println("  - Initialized aiVideoUrl");
        }
    }

    // =============================
    // 🔹 Add Unit (for subtopics) - DIFFERENT from head units
    // =============================
 // =============================
 // 🔹 Add Unit (return inserted subunit ID) - FIXED for special subjects
 // =============================
 public String addUnit(WrapperUnit data) {
     System.out.println("📥 Received addUnit request");
     System.out.println("🧩 RootUnitId: " + data.getRootId());
     System.out.println("🧩 ParentId: " + data.getParentId());
     System.out.println("🧩 UnitName: " + data.getUnitName());
     System.out.println("🖼️ Image URLs: " + (data.getImageUrls() != null ? data.getImageUrls() : "null"));
     System.out.println("🎵 Audio Files: " + (data.getAudioFileId() != null ? data.getAudioFileId() : "null"));
     System.out.println("🏷️ Tags: " + (data.getTags() != null ? data.getTags() : "null"));

     // ✅ FIX: For special subjects without standard, we need to check if this is a new root unit
     List<String> subjectsWithoutStandard = Arrays.asList("NEET Previous Questions", "Formulas");
     String subjectName = data.getSubjectName();
     
     // Check if this subject doesn't require standard and we're trying to add a root unit
     if (subjectsWithoutStandard.contains(subjectName) && 
         (data.getParentId() == null || data.getParentId().isEmpty() || 
          data.getParentId().equals(data.getRootId()))) {
         
         System.out.println("🎯 Creating new head unit for special subject: " + subjectName);
         
         // Create a new UnitRequest (head unit) for special subjects
         UnitRequest newHeadUnit = new UnitRequest();
         newHeadUnit.setId(new ObjectId().toString());
         newHeadUnit.setUnitName(data.getUnitName());
         newHeadUnit.setExplanation(data.getExplanation());
         
         // Set image URLs
         if (data.getImageUrls() != null && !data.getImageUrls().isEmpty()) {
             newHeadUnit.setImageUrls(new ArrayList<>(data.getImageUrls()));
         } else {
             newHeadUnit.setImageUrls(new ArrayList<>());
         }
         
         // Set audio files
         if (data.getAudioFileId() != null && !data.getAudioFileId().isEmpty()) {
             newHeadUnit.setAudioFileId(new ArrayList<>(data.getAudioFileId()));
         } else {
             newHeadUnit.setAudioFileId(new ArrayList<>());
         }
         
         // Set tags
         if (data.getTags() != null && !data.getTags().isEmpty()) {
             newHeadUnit.setTags(new ArrayList<>(data.getTags()));
         } else {
             newHeadUnit.setTags(new ArrayList<>());
         }
         
         newHeadUnit.setAiVideoUrl(data.getAiVideoUrl() != null ? data.getAiVideoUrl() : "");
         newHeadUnit.setUnits(new ArrayList<>()); // Initialize nested units list
         newHeadUnit.setStandard(null); // No standard for these subjects
         
         // Save as a new head unit
         MongoTemplate mongoTemplate = getTemplate(data.getDbname());
         mongoTemplate.save(newHeadUnit, subjectName);
         
         System.out.println("✅ New head unit created for special subject: " + data.getUnitName());
         return newHeadUnit.getId();
     }
     
     // Original logic for subjects with standard or nested units
     UnitRequest root = getById(data.getRootId(), subjectName, data.getDbname());
     if (root == null) {
         System.out.println("❌ Root unit not found");
         return null;
     }

     Unit unit = new Unit();
     unit.setId(new ObjectId().toString());
     unit.setParentId(data.getParentId());
     unit.setUnitName(data.getUnitName());
     unit.setExplanation(data.getExplanation());
     
     // Set image URLs
     if (data.getImageUrls() != null && !data.getImageUrls().isEmpty()) {
         unit.setImageUrls(new ArrayList<>(data.getImageUrls()));
         System.out.println("✅ Setting " + data.getImageUrls().size() + " image URLs");
     } else {
         unit.setImageUrls(new ArrayList<>());
         System.out.println("ℹ️ No image URLs provided, setting empty list");
     }
     
     // Set audio files
     if (data.getAudioFileId() != null && !data.getAudioFileId().isEmpty()) {
         unit.setAudioFileId(new ArrayList<>(data.getAudioFileId()));
         System.out.println("✅ Setting " + data.getAudioFileId().size() + " audio files");
     } else {
         unit.setAudioFileId(new ArrayList<>());
         System.out.println("ℹ️ No audio files provided, setting empty list");
     }

     if (data.getTags() != null && !data.getTags().isEmpty()) {
         unit.setTags(new ArrayList<>(data.getTags()));
         System.out.println("✅ Setting " + data.getTags().size() + " tags: " + data.getTags());
     } else {
         unit.setTags(new ArrayList<>());
         System.out.println("ℹ️ No tags provided, setting empty list");
     }
     
     unit.setAiVideoUrl(data.getAiVideoUrl() != null ? data.getAiVideoUrl() : "");
     unit.setUnits(new ArrayList<>()); // initialize nested units list

     boolean inserted;
     if (root.getId().equals(data.getParentId())) {
         if (root.getUnits() == null) root.setUnits(new ArrayList<>());
         root.getUnits().add(unit);
         inserted = true;
     } else {
         inserted = insertIntoParent(root.getUnits(), data.getParentId(), unit);
     }

     if (!inserted) {
         System.out.println("⚠️ Parent ID not found");
         return null;
     }

     MongoTemplate mongoTemplate = getTemplate(data.getDbname());
     mongoTemplate.save(root, subjectName);
     System.out.println("✅ Unit added successfully: " + unit.getUnitName() + " with " + unit.getImageUrls().size() + " images");

     return unit.getId();
 }
    // =============================
    // 🔹 Recursive insertion helper for subtopics
    // =============================
    private boolean insertIntoParent(List<Unit> units, String targetParentId, Unit newUnit) {
        if (units == null) return false;

        for (Unit u : units) {
            if (u.getId().equals(targetParentId)) {
                if (u.getUnits() == null) u.setUnits(new ArrayList<>());
                u.getUnits().add(newUnit);
                System.out.println("✅ Found parent and added subtopic");
                return true;
            }
            if (u.getUnits() != null && !u.getUnits().isEmpty()) {
                if (insertIntoParent(u.getUnits(), targetParentId, newUnit)) return true;
            }
        }

        return false;
    }

    // =============================
    // 🔹 Update Unit (for subtopics)
    // =============================
    public boolean updateUnit(WrapperUnit data) {
        System.out.println("✏️ Received updateUnit request for: " + data.getUnitName());
        System.out.println("🏷️ Tags in update: " + (data.getTags() != null ? data.getTags() : "null"));

        UnitRequest root = getById(data.getRootId(), data.getSubjectName(), data.getDbname());
        if (root == null) {
            System.out.println("❌ Root unit not found");
            return false;
        }

        boolean updated = false;

        // Check if root is the target (shouldn't happen for subtopics)
        if (root.getId().equals(data.getParentId())) {
            // This is updating a head unit via subtopic API - shouldn't happen
            System.out.println("⚠️ Warning: Updating head unit via subtopic API");
            root.setUnitName(data.getUnitName());
            root.setExplanation(data.getExplanation());
            root.setImageUrls(data.getImageUrls());
            root.setAudioFileId(data.getAudioFileId());
            root.setTags(data.getTags());
            root.setAiVideoUrl(data.getAiVideoUrl());
            updated = true;
        } else {
            updated = updateRecursive(root.getUnits(), data);
        }

        if (updated) {
            MongoTemplate mongoTemplate = getTemplate(data.getDbname());
            mongoTemplate.save(root, data.getSubjectName());
            System.out.println("✅ Unit updated successfully");
        } else {
            System.out.println("⚠️ Parent ID not found");
        }

        return updated;
    }

    // Recursive helper for updating nested units
    private boolean updateRecursive(List<Unit> units, WrapperUnit data) {
        if (units == null) return false;

        for (Unit u : units) {
            if (u.getId().equals(data.getParentId())) {
                u.setUnitName(data.getUnitName());
                u.setExplanation(data.getExplanation());
                u.setImageUrls(data.getImageUrls());
                u.setAudioFileId(data.getAudioFileId());
                u.setTags(data.getTags());
                u.setAiVideoUrl(data.getAiVideoUrl());
                return true;
            }
            if (u.getUnits() != null && !u.getUnits().isEmpty()) {
                if (updateRecursive(u.getUnits(), data)) return true;
            }
        }

        return false;
    }

    // =============================
    // 🔹 Delete Unit (for subtopics)
    // =============================
    public boolean deleteUnit(WrapperUnit data) {
        System.out.println("🗑️ Deleting unit with ID: " + data.getParentId());

        UnitRequest root = getById(data.getRootId(), data.getSubjectName(), data.getDbname());
        if (root == null) {
            System.out.println("❌ Root unit not found");
            return false;
        }

        boolean deleted = false;

        // If root is target (shouldn't happen for subtopics)
        if (root.getId().equals(data.getParentId())) {
            System.out.println("⚠️ Warning: Deleting head unit via subtopic API");
            if (root.getUnits() != null) {
                for (Unit u : root.getUnits()) deleteAllFiles(u);
            }
            MongoTemplate mongoTemplate = getTemplate(data.getDbname());
            mongoTemplate.remove(Query.query(Criteria.where("_id").is(root.getId())), UnitRequest.class, data.getSubjectName());
            System.out.println("🗑️ Root unit deleted");
            return true;
        }

        // Otherwise, recursively delete from nested units
        if (root.getUnits() != null) {
            deleted = deleteRecursive(root.getUnits(), data.getParentId());
        }

        if (deleted) {
            MongoTemplate mongoTemplate = getTemplate(data.getDbname());
            mongoTemplate.save(root, data.getSubjectName());
            System.out.println("✅ Unit deleted successfully");
        } else {
            System.out.println("⚠️ Parent ID not found");
        }

        return deleted;
    }

    // Recursive helper for deleting nested units
    private boolean deleteRecursive(List<Unit> units, String targetId) {
        if (units == null) return false;

        Iterator<Unit> iterator = units.iterator();
        while (iterator.hasNext()) {
            Unit u = iterator.next();
            if (u.getId().equals(targetId)) {
                deleteAllFiles(u);
                iterator.remove();
                return true;
            }
            if (u.getUnits() != null && !u.getUnits().isEmpty()) {
                if (deleteRecursive(u.getUnits(), targetId)) return true;
            }
        }

        return false;
    }

    // =============================
    // 🔹 File Management (S3)
    // =============================
    private void deleteFileFromS3(String fileUrl) {
        if (fileUrl == null || !fileUrl.contains(".amazonaws.com/")) return;

        String fileKey = fileUrl.split(".amazonaws.com/")[1];
        try (S3Client s3 = S3Client.builder()
                .region(region)
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build()) {
            s3.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(fileKey)
                    .build());
        } catch (Exception e) {
            System.err.println("❌ S3 delete failed: " + e.getMessage());
        }
    }

    private void deleteAllFiles(Unit unit) {
        if (unit.getAudioFileId() != null) unit.getAudioFileId().forEach(this::deleteFileFromS3);
        if (unit.getImageUrls() != null) unit.getImageUrls().forEach(this::deleteFileFromS3);
        if (unit.getUnits() != null) unit.getUnits().forEach(this::deleteAllFiles);
    }

    // =============================
    // 🔹 Utility
    // =============================
    public UnitRequest getById(String id, String collectionName, String dbName) {
        MongoTemplate mongoTemplate = getTemplate(dbName);
        try {
            UnitRequest unit = mongoTemplate.findById(new ObjectId(id), UnitRequest.class, collectionName);
            if (unit != null) {
                ensureUnitStructure(unit);
            }
            return unit;
        } catch (IllegalArgumentException e) {
            UnitRequest unit = mongoTemplate.findById(id, UnitRequest.class, collectionName);
            if (unit != null) {
                ensureUnitStructure(unit);
            }
            return unit;
        }
    }
}