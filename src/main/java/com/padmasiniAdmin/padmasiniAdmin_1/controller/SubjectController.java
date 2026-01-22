package com.padmasiniAdmin.padmasiniAdmin_1.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.padmasiniAdmin.padmasiniAdmin_1.model.Subject;
import com.padmasiniAdmin.padmasiniAdmin_1.model.UnitRequest;
import com.padmasiniAdmin.padmasiniAdmin_1.repository.SubjectRepository;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api")  // ADD THIS LINE - All endpoints in this controller will be prefixed with /api
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class SubjectController {
    
    @Autowired
    SubjectRepository repo;
    
    @Autowired
    private MongoTemplate mongoTemplate;

    // List of subjects that don't require standard
    private final List<String> SUBJECTS_WITHOUT_STANDARD = Arrays.asList(
        "NEET Previous Questions", 
        "Formulas",
        "neet previous questions",  // lowercase versions for consistency
        "formulas"
    );

    @PostMapping("/addSubject")
    public ResponseEntity<?> addSubject(@RequestBody Subject subject) {
        String name = subject.getName().trim().toLowerCase();
        if(name.isEmpty()) {
            return ResponseEntity.badRequest().body("please enter a subject name");
        }
        
        Subject dupSubject = repo.findByName(name);
        if(dupSubject != null && dupSubject.getName().equals(name)) {
            return ResponseEntity.badRequest().body("Subject name already exist");
        }
        
        subject.setName(name);
        repo.save(subject);
        
        // Check if this subject doesn't need standard
        if (!SUBJECTS_WITHOUT_STANDARD.contains(name)) {
            System.out.println("✅ Subject '" + subject.getName() + "' requires standard selection");
        } else {
            System.out.println("ℹ️ Subject '" + subject.getName() + "' does NOT require standard");
        }
        
        return ResponseEntity.ok("subject added successfully");
    }
    
    @GetMapping("/getAllSubjects")
    public List<Subject> fetchSubject(HttpServletRequest req) {
        System.out.println("subject fetched successfully");
        Cookie[] cookie = req.getCookies();
        if(cookie != null) {
            for(Cookie c : cookie) {
                System.out.println(c);
            }
        }
        
        List<Subject> subject = repo.findAll();
        for(Subject sub : subject) {
            String formattedName = sub.getName().substring(0, 1).toUpperCase() + sub.getName().substring(1).toLowerCase();
            sub.setName(formattedName);
        }
        return subject;
    }
    
    @PutMapping("/updateSubject/{name}")
    public ResponseEntity<?> update(@RequestBody Subject subject, @PathVariable String subjectName) {
        String name = subjectName.trim().toLowerCase();
        if(name.isEmpty()) {
            return ResponseEntity.badRequest().body("please enter a subject name");
        }
        if(subject == null) {
            return ResponseEntity.badRequest().body("please select a subject");
        }
        
        Subject existing = repo.findByName(name);
        System.out.println(existing.getName());
        if (existing != null) {
            existing.setName(subject.getName().toLowerCase()); // or update other fields
            repo.save(existing);
            return ResponseEntity.ok("Subject updated successfully");
        }
        else return ResponseEntity.badRequest().body("no such subject exist");
    }
    
    @DeleteMapping("/deleteSubject/{name}")
    public ResponseEntity<?> delete(@PathVariable String subjectName) {
        String name = subjectName.trim().toLowerCase();
        if(name.isEmpty()) {
            return ResponseEntity.badRequest().body("please enter a subject name");
        }
        long del = repo.deleteByName(name);
        mongoTemplate.dropCollection(name);
        if(del == 0) return ResponseEntity.badRequest().body("no such subject exist");
        else return ResponseEntity.ok("subject and its data deleted successfully");
    }
    
    // ==================== NEW ENDPOINTS FOR UNITS WITHOUT STANDARD ====================
    
    /**
     * Get units for subjects that don't require standard
     */
    @GetMapping("/getUnitsWithoutStandard/{dbname}/{subjectName}")
    public List<UnitRequest> getUnitsWithoutStandard(@PathVariable String dbname,
                                                    @PathVariable String subjectName) {
        System.out.println("🔍 Getting units for subject without standard: " + subjectName);
        
        // Convert subject name to proper case for comparison
        String searchSubjectName = subjectName.trim();
        
        // Check if this subject is in the list of subjects without standard
        boolean isSubjectWithoutStandard = SUBJECTS_WITHOUT_STANDARD.stream()
            .anyMatch(sub -> sub.equalsIgnoreCase(searchSubjectName));
        
        if (!isSubjectWithoutStandard) {
            System.out.println("⚠️ Warning: Subject '" + subjectName + "' typically requires standard");
        }
        
        // Query for units with standard "N/A", empty, or null
        Query query = new Query(new Criteria().orOperator(
            Criteria.where("standard").is("N/A"),
            Criteria.where("standard").is(""),
            Criteria.where("standard").exists(false)
        ));
        
        List<UnitRequest> units = mongoTemplate.find(query, UnitRequest.class, subjectName);
        
        // If no units found with special standard values, try getting all units
        if (units == null || units.isEmpty()) {
            units = mongoTemplate.findAll(UnitRequest.class, subjectName);
        }
        
        System.out.println("✅ Found " + (units != null ? units.size() : 0) + " units for subject: " + subjectName);
        return units != null ? units : new ArrayList<>();
    }
    
    /**
     * Check if a subject requires standard selection
     */
    @GetMapping("/checkSubjectRequiresStandard/{subjectName}")
    public ResponseEntity<?> checkSubjectRequiresStandard(@PathVariable String subjectName) {
        String searchName = subjectName.trim();
        boolean requiresStandard = true;
        
        // Check if subject name matches any in the list (case-insensitive)
        for (String subjectWithoutStandard : SUBJECTS_WITHOUT_STANDARD) {
            if (subjectWithoutStandard.equalsIgnoreCase(searchName)) {
                requiresStandard = false;
                break;
            }
        }
        
        return ResponseEntity.ok(requiresStandard);
    }
    
    /**
     * Get list of subjects that don't require standard
     */
    @GetMapping("/getSubjectsWithoutStandard")
    public List<String> getSubjectsWithoutStandard() {
        List<String> result = new ArrayList<>();
        for (String subject : SUBJECTS_WITHOUT_STANDARD) {
            // Return properly formatted names
            String formatted = subject.substring(0, 1).toUpperCase() + subject.substring(1).toLowerCase();
            result.add(formatted);
        }
        return result;
    }
}