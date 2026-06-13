package com.example.spendingtracker.data.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "expenses")
public class Expense {

    @PrimaryKey(autoGenerate = true)
    private int localId;

    
    private String firebaseId;

    private String userId;  
    private String title;
    private double amount;
    private String category;
    private String note;
    private String imagePath;   
    private String imageUrl;    
    private long date;
    private String type; 
    private boolean synced; 

    public Expense() {}

    @Ignore
    public Expense(String title, double amount, String category, String note,
                   String imagePath, long date, String type) {
        this.title = title;
        this.amount = amount;
        this.category = category;
        this.note = note;
        this.imagePath = imagePath;
        this.date = date;
        this.type = type;
        this.synced = false;
    }

    
    public int getLocalId() { return localId; }
    public void setLocalId(int localId) { this.localId = localId; }
    public String getFirebaseId() { return firebaseId; }
    public void setFirebaseId(String firebaseId) { this.firebaseId = firebaseId; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public long getDate() { return date; }
    public void setDate(long date) { this.date = date; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isSynced() { return synced; }
    public void setSynced(boolean synced) { this.synced = synced; }
}
