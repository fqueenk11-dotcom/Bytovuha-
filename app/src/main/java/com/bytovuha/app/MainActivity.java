package com.bytovuha.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView nav;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (!Prefs.getb(this, "onboarded", false)) {
            Intent i = new Intent(this, SetupActivity.class);
            i.putExtra("first", true);
            startActivity(i);
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        nav = findViewById(R.id.nav);
        nav.setOnItemSelectedListener(item -> { show(item.getItemId()); return true; });
        if (s == null) nav.setSelectedItemId(R.id.nav_home);

        Notifier.createChannels(this);
        Notifier.rescheduleAll(this);
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                && !Prefs.getb(this, "asked_notif", false)) {
            Prefs.putb(this, "asked_notif", true);
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 10);
        }
    }

    private void show(int id) {
        Fragment f;
        if (id == R.id.nav_quests) f = new QuestsFragment();
        else if (id == R.id.nav_health) f = new HealthFragment();
        else if (id == R.id.nav_char) f = new CharacterFragment();
        else if (id == R.id.nav_stats) f = new StatsFragment();
        else f = new HomeFragment();
        getSupportFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.fade_in, R.anim.fade_out)
                .replace(R.id.container, f)
                .commit();
    }
}
