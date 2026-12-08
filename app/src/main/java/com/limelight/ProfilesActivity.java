package com.limelight;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.widget.ImageButton;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.limelight.profiles.ProfilesAdapter;
import com.limelight.profiles.ProfilesManager;
import com.limelight.utils.UiHelper;

public class ProfilesActivity extends AppCompatActivity implements ProfilesManager.ProfileChangeListener {
    private ProfilesAdapter adapter;
    private RecyclerView recyclerView;
    private View emptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profiles);

        // Setup RecyclerView
        recyclerView = findViewById(R.id.profilesRecyclerView);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        adapter = new ProfilesAdapter(this);
        recyclerView.setAdapter(adapter);

        // Like the settings: cards per group, in a centered column of readable width
        recyclerView.addItemDecoration(new ProfilesAdapter.CardDecoration(this));
        recyclerView.setClipToPadding(false);
        final float density = getResources().getDisplayMetrics().density;
        recyclerView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            int side = Math.max(Math.round(12 * density), (right - left - Math.round(900 * density)) / 2);
            int end = Math.round(96 * density); // room for the add button
            if (v.getPaddingLeft() != side || v.getPaddingRight() != side || v.getPaddingBottom() != end) {
                v.post(() -> v.setPadding(side, v.getPaddingTop(), side, end));
            }
        });

        // Drag a row (by its handle, or after a long press) to change the order of the profiles
        ItemTouchHelper touchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            private boolean moved;

            @Override
            public int getMovementFlags(@androidx.annotation.NonNull RecyclerView rv,
                                        @androidx.annotation.NonNull RecyclerView.ViewHolder holder) {
                // Only profile rows move (not the group titles)
                return adapter.isProfile(holder.getBindingAdapterPosition())
                        ? super.getMovementFlags(rv, holder) : 0;
            }

            @Override
            public boolean onMove(@androidx.annotation.NonNull RecyclerView rv,
                                  @androidx.annotation.NonNull RecyclerView.ViewHolder from,
                                  @androidx.annotation.NonNull RecyclerView.ViewHolder to) {
                int fromPos = from.getBindingAdapterPosition();
                int toPos = to.getBindingAdapterPosition();
                if (!adapter.canMove(fromPos, toPos)) {
                    return false;
                }
                adapter.moveItem(fromPos, toPos);
                moved = true;
                return true;
            }

            @Override
            public void onSwiped(@androidx.annotation.NonNull RecyclerView.ViewHolder viewHolder, int direction) {
            }

            @Override
            public void onSelectedChanged(RecyclerView.ViewHolder viewHolder, int actionState) {
                super.onSelectedChanged(viewHolder, actionState);
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                    // Lift the dragged card
                    viewHolder.itemView.setScaleX(1.02f);
                    viewHolder.itemView.setScaleY(1.02f);
                }
            }

            @Override
            public void clearView(@androidx.annotation.NonNull RecyclerView rv,
                                  @androidx.annotation.NonNull RecyclerView.ViewHolder viewHolder) {
                super.clearView(rv, viewHolder);
                viewHolder.itemView.setScaleX(1f);
                viewHolder.itemView.setScaleY(1f);
                if (moved) {
                    moved = false;
                    ProfilesManager.getInstance().saveOrder(ProfilesActivity.this);
                }
            }
        });
        touchHelper.attachToRecyclerView(recyclerView);
        adapter.setDragStarter(touchHelper::startDrag);

        // Setup empty state
        emptyState = findViewById(R.id.emptyState);

        // Setup FloatingActionButton
        FloatingActionButton fab = findViewById(R.id.addProfileFab);
        fab.setOnClickListener(v -> {
            Intent intent = new Intent(this, EditProfileActivity.class);
            startActivity(intent);
        });

        // Register for profile changes
        ProfilesManager.getInstance().addListener(this);

        updateUI();

        UiHelper.notifyNewRootView(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ProfilesManager.getInstance().removeListener(this);
    }

    @Override
    public void onProfilesChanged() {
        runOnUiThread(this::updateUI);
    }

    private void updateUI() {
        int profileCount = ProfilesManager.getInstance().getProfiles().size();
        if (profileCount == 0) {
            recyclerView.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyState.setVisibility(View.GONE);
        }
        // What applies right now: an override, or network groups that are off
        com.limelight.profiles.SettingsProfile forced = ProfilesManager.getInstance().getForced();
        boolean presetsOn = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean(com.limelight.preferences.PreferenceConfiguration.NETWORK_PRESETS_PREF_STRING, false);
        if (forced != null) {
            adapter.setStatus(getString(R.string.profiles_status_override, forced.getName()),
                    androidx.core.content.ContextCompat.getColor(this, R.color.profileGroupOverride));
        }
        else if (!presetsOn) {
            adapter.setStatus(getString(R.string.profiles_status_presets_off),
                    androidx.core.content.ContextCompat.getColor(this, R.color.settingsAccent));
        }
        else {
            adapter.setStatus(null, 0);
        }
        adapter.rebuild();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // The network presets setting may have changed meanwhile
        adapter.rebuild();
        updateUI();
    }
}