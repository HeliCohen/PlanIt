package com.example.planit;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class SignUp extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int PERMISSION_GALLERY = 101;
    private static final String PREFS_NAME = "UserProfilePrefs";
    private static final String KEY_PICTURE_URI = "pictureUri";

    private EditText etFirstName, etLastName, etEmail, etDob, etPassword, etConfirmPassword;
    private Button btnSelectImage, btnSignUp;
    private ImageView ivProfileImage;

    private Uri selectedImageUri;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);

        mAuth = FirebaseAuth.getInstance();

        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etEmail = findViewById(R.id.etEmail);
        etDob = findViewById(R.id.etDob);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        ivProfileImage = findViewById(R.id.profileImageView);
        btnSelectImage = findViewById(R.id.btnSelectImage);
        btnSignUp = findViewById(R.id.btnSignUp);

        btnSelectImage.setOnClickListener(v -> requestGalleryPermission());
        ivProfileImage.setOnClickListener(v -> requestGalleryPermission());
        btnSignUp.setOnClickListener(v -> registerUser());
    }

    private void requestGalleryPermission() {
        String perm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;

        if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{perm}, PERMISSION_GALLERY);
        } else {
            openGallery();
        }
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_GALLERY && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openGallery();
        } else {
            Toast.makeText(this, "יש לאשר גישה לגלריה כדי לבחור תמונה", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
            selectedImageUri = data.getData();
            Glide.with(this).load(selectedImageUri).centerCrop().into(ivProfileImage);
        }
    }

    private void registerUser() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String dob = etDob.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirm = etConfirmPassword.getText().toString().trim();

        if (firstName.isEmpty() || lastName.isEmpty() || email.isEmpty() ||
                dob.isEmpty() || password.isEmpty() || confirm.isEmpty()) {
            Toast.makeText(this, "אנא מלאי את כל השדות", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!password.equals(confirm)) {
            Toast.makeText(this, "הסיסמאות אינן תואמות", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "הסיסמה חייבת לפחות 6 תווים", Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d("SignUp", "Starting user registration...");

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    Log.d("SignUp", "User created successfully in Auth");
                    String uid = authResult.getUser().getUid();

                    // שמירת התמונה לוקאלית אם נבחרה
                    if (selectedImageUri != null) {
                        saveImageLocally();
                    }

                    // שמירת הנתונים למסד הנתונים
                    saveUserToDatabase(uid, firstName, lastName, email, dob);
                })
                .addOnFailureListener(e -> {
                    Log.e("SignUp", "Failed to create user: " + e.getMessage());
                    Toast.makeText(this, "שגיאה בהרשמה: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void saveImageLocally() {
        if (selectedImageUri != null) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            prefs.edit().putString(KEY_PICTURE_URI, selectedImageUri.toString()).apply();
            Log.d("SignUp", "Image saved locally: " + selectedImageUri.toString());
        }
    }

    private void saveUserToDatabase(String uid, String firstName, String lastName, String email, String dob) {
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("firstName", firstName);
        userMap.put("lastName", lastName);
        userMap.put("email", email);
        userMap.put("dob", dob);
        userMap.put("picture", ""); // ריק כי אנחנו לא שומרים ב-Firebase

        Log.d("SignUp", "Attempting to save user to database...");

        FirebaseDatabase.getInstance().getReference("Users").child(uid).setValue(userMap)
                .addOnSuccessListener(aVoid -> {
                    Log.d("SignUp", "User saved successfully to database!");

                    // יצירת פופ־אפ הודעה
                    new androidx.appcompat.app.AlertDialog.Builder(SignUp.this)
                            .setTitle("נרשמת בהצלחה!")
                            .setMessage("נא להתחבר לאפליקציה")
                            .setPositiveButton("אישור", (dialog, which) -> {
                                // התנתקות לפני המעבר למסך התחברות
                                mAuth.signOut();
                                Intent intent = new Intent(SignUp.this, LoginActivity.class);
                                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                                startActivity(intent);
                                finish();
                            })
                            .setCancelable(false) // שלא יוכל לסגור בלי ללחוץ אישור
                            .show();

                })
                .addOnFailureListener(e -> {
                    Log.e("SignUp", "Failed to save user to database: " + e.getMessage());
                    Toast.makeText(SignUp.this, "שגיאה בשמירת הנתונים: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    if (mAuth.getCurrentUser() != null) {
                        mAuth.getCurrentUser().delete();
                    }
                });
    }
}