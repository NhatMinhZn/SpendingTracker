package com.example.spendingtracker.data.model;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "budgets",
        indices = {@Index(value = {"category", "monthYear"}, unique = true)})
public class Budget {
    @PrimaryKey(autoGenerate = true)
    private int id;
    private String category;
    private double monthlyLimit;
    private String monthYear; 

    public Budget(String category, double monthlyLimit, String monthYear) {
        this.category = category;
        this.monthlyLimit = monthlyLimit;
        this.monthYear = monthYear;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getMonthlyLimit() { return monthlyLimit; }
    public void setMonthlyLimit(double monthlyLimit) { this.monthlyLimit = monthlyLimit; }
    public String getMonthYear() { return monthYear; }
    public void setMonthYear(String monthYear) { this.monthYear = monthYear; }
}
