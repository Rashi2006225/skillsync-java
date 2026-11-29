package com.skillsynch.model;

import org.bson.types.ObjectId;

import java.util.ArrayList;
import java.util.List;

public class Student {

    private ObjectId id;
    private ObjectId userId;
    private String name;
    private String rollNo;
    private String branch;
    private int year;
    private double cgpa;
    private List<SkillEntry> skills = new ArrayList<>();
    private ObjectId resumeFileId;      // file stored in MongoDB GridFS, null = no resume
    private String resumeFileName;

    public ObjectId getId() { return id; }
    public void setId(ObjectId id) { this.id = id; }
    public ObjectId getUserId() { return userId; }
    public void setUserId(ObjectId userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRollNo() { return rollNo; }
    public void setRollNo(String rollNo) { this.rollNo = rollNo; }
    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public double getCgpa() { return cgpa; }
    public void setCgpa(double cgpa) { this.cgpa = cgpa; }
    public List<SkillEntry> getSkills() { return skills; }
    public void setSkills(List<SkillEntry> skills) { this.skills = skills; }
    public ObjectId getResumeFileId() { return resumeFileId; }
    public void setResumeFileId(ObjectId resumeFileId) { this.resumeFileId = resumeFileId; }
    public String getResumeFileName() { return resumeFileName; }
    public void setResumeFileName(String resumeFileName) { this.resumeFileName = resumeFileName; }
}