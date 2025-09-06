package com.example.planit;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.airbnb.lottie.LottieAnimationView;

public class SplashActivity extends AppCompatActivity {

    private static final int CONFETTI_DELAY = 1000;       // מתי הקונפטי מתחיל
    private static final int SPLASH_DURATION = 3500;      // כמה זמן לפני שממשיכים הלאה

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView logoImage = findViewById(R.id.logoImage);
        LottieAnimationView confetti = findViewById(R.id.confettiAnimation);


        // מעבר למסך הבא (למשל LoginActivity) אחרי 3.5 שניות
        new Handler().postDelayed(() -> {
            Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
            startActivity(intent);
            finish(); // כדי לא לחזור למסך הזה אם לוחצים Back
        }, SPLASH_DURATION);
    }
}
