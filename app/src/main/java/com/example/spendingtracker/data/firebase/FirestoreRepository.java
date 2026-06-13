package com.example.spendingtracker.data.firebase;

import android.net.Uri;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.spendingtracker.data.model.Expense;
import com.example.spendingtracker.data.model.User;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirestoreRepository {
    private static final String TAG = "FirestoreRepo";
    private static final String USERS = "users";
    private static final String EXPENSES = "expenses";
    private static final String BUDGETS = "budgets";

    private final FirebaseFirestore db;
    private final FirebaseStorage storage;
    private final String userId;

    public FirestoreRepository(String userId) {
        this.db = FirebaseManager.getInstance().db;
        this.storage = FirebaseManager.getInstance().storage;
        this.userId = userId;
    }

    
    public void saveUserProfile(User user, OnCompleteListener<Void> listener) {
        db.collection(USERS).document(userId)
                .set(user)
                .addOnSuccessListener(v -> listener.onSuccess(null))
                .addOnFailureListener(listener::onFailure);
    }

    public LiveData<User> getUserProfile() {
        MutableLiveData<User> data = new MutableLiveData<>();
        db.collection(USERS).document(userId)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) return;
                    User user = snap.toObject(User.class);
                    data.postValue(user);
                });
        return data;
    }

    public void updateUserProfile(Map<String, Object> fields, OnCompleteListener<Void> listener) {
        db.collection(USERS).document(userId)
                .update(fields)
                .addOnSuccessListener(v -> listener.onSuccess(null))
                .addOnFailureListener(listener::onFailure);
    }

    
    public void addExpense(Expense expense, OnCompleteListener<String> listener) {
        Map<String, Object> data = expenseToMap(expense);
        db.collection(USERS).document(userId)
                .collection(EXPENSES)
                .add(data)
                .addOnSuccessListener(ref -> listener.onSuccess(ref.getId()))
                .addOnFailureListener(listener::onFailure);
    }

    public void updateExpense(String firebaseId, Expense expense, OnCompleteListener<Void> listener) {
        Map<String, Object> data = expenseToMap(expense);
        db.collection(USERS).document(userId)
                .collection(EXPENSES).document(firebaseId)
                .set(data)
                .addOnSuccessListener(v -> listener.onSuccess(null))
                .addOnFailureListener(listener::onFailure);
    }

    public void deleteExpense(String firebaseId, OnCompleteListener<Void> listener) {
        db.collection(USERS).document(userId)
                .collection(EXPENSES).document(firebaseId)
                .delete()
                .addOnSuccessListener(v -> listener.onSuccess(null))
                .addOnFailureListener(listener::onFailure);
    }

    public LiveData<List<Expense>> getAllExpenses() {
        MutableLiveData<List<Expense>> data = new MutableLiveData<>();
        db.collection(USERS).document(userId)
                .collection(EXPENSES)
                .orderBy("date", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) {
                        Log.e(TAG, "Error fetching expenses", e);
                        return;
                    }
                    List<Expense> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Expense expense = mapToExpense(doc);
                        if (expense != null) list.add(expense);
                    }
                    data.postValue(list);
                });
        return data;
    }

    
    public void uploadExpenseImage(Uri imageUri, OnCompleteListener<String> listener) {
        String path = "expenses/" + userId + "/" + System.currentTimeMillis() + ".jpg";
        StorageReference ref = storage.getReference(path);
        ref.putFile(imageUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) throw task.getException();
                    return ref.getDownloadUrl();
                })
                .addOnSuccessListener(uri -> listener.onSuccess(uri.toString()))
                .addOnFailureListener(listener::onFailure);
    }

    
    private Map<String, Object> expenseToMap(Expense e) {
        Map<String, Object> m = new HashMap<>();
        m.put("title", e.getTitle());
        m.put("amount", e.getAmount());
        m.put("category", e.getCategory());
        m.put("note", e.getNote() != null ? e.getNote() : "");
        m.put("imageUrl", e.getImageUrl() != null ? e.getImageUrl() : "");
        m.put("date", e.getDate());
        m.put("type", e.getType());
        m.put("userId", userId);
        return m;
    }

    private Expense mapToExpense(DocumentSnapshot doc) {
        try {
            Expense e = new Expense();
            e.setFirebaseId(doc.getId());
            e.setTitle(doc.getString("title"));
            e.setAmount(doc.getDouble("amount") != null ? doc.getDouble("amount") : 0);
            e.setCategory(doc.getString("category"));
            e.setNote(doc.getString("note"));
            e.setImageUrl(doc.getString("imageUrl"));
            e.setDate(doc.getLong("date") != null ? doc.getLong("date") : 0);
            e.setType(doc.getString("type"));
            e.setUserId(doc.getString("userId"));
            e.setSynced(true);
            return e;
        } catch (Exception ex) {
            Log.e(TAG, "Error parsing expense", ex);
            return null;
        }
    }

    public interface OnCompleteListener<T> {
        void onSuccess(T result);
        void onFailure(Exception e);
    }
}
