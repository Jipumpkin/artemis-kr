package com.limelight.grid;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.limelight.PcView;
import com.limelight.R;
import com.limelight.nvstream.http.ComputerDetails;
import com.limelight.nvstream.http.PairingManager;
import com.limelight.preferences.PreferenceConfiguration;

import java.util.Collections;
import java.util.Comparator;

public class PcGridAdapter extends GenericGridAdapter<PcView.ComputerObject> {

    /**
     * The power button of a PC card: wake an offline PC, put an online one to sleep, or pair.
     */
    public interface OnPowerClickListener {
        void onPowerClick(PcView.ComputerObject computer);
    }

    private OnPowerClickListener powerClickListener;

    public void setOnPowerClickListener(OnPowerClickListener listener) {
        powerClickListener = listener;
        notifyDataSetChanged();
    }

    private static final int DOT_ONLINE = 0xFF639922;
    private static final int DOT_OFFLINE = 0xFF888780;
    private static final int DOT_UNKNOWN = 0xFFBA7517;

    private static void setPowerButton(android.widget.ImageView button, int iconRes, int background, int iconColor) {
        android.graphics.drawable.GradientDrawable circle = new android.graphics.drawable.GradientDrawable();
        circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        circle.setColor(background);
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x40FFFFFF), circle, null));
        button.setImageResource(iconRes);
        button.setImageTintList(android.content.res.ColorStateList.valueOf(iconColor));
    }

    public PcGridAdapter(Context context, PreferenceConfiguration prefs) {
        super(context, getLayoutIdForPreferences(prefs));
    }

    private static int getLayoutIdForPreferences(PreferenceConfiguration prefs) {
        return R.layout.pc_grid_item;
    }

    public void updateLayoutWithPreferences(Context context, PreferenceConfiguration prefs) {
        // This will trigger the view to reload with the new layout
        setLayoutId(getLayoutIdForPreferences(prefs));
    }

    public void addComputer(PcView.ComputerObject computer) {
        itemList.add(computer);
        sortList();
    }

    private void sortList() {
        Collections.sort(itemList, new Comparator<PcView.ComputerObject>() {
            @Override
            public int compare(PcView.ComputerObject lhs, PcView.ComputerObject rhs) {
                return lhs.details.name.toLowerCase().compareTo(rhs.details.name.toLowerCase());
            }
        });
    }

    public boolean removeComputer(PcView.ComputerObject computer) {
        return itemList.remove(computer);
    }

    @Override
    public void populateView(View parentView, ImageView imgView, RelativeLayout gridMask, ProgressBar prgView, TextView txtView, ImageView overlayView, PcView.ComputerObject obj) {
        // Online / offline dot in the top corner
        View dot = parentView.findViewById(R.id.pc_status_dot);
        if (dot != null) {
            int color = obj.details.state == ComputerDetails.State.ONLINE ? DOT_ONLINE
                    : obj.details.state == ComputerDetails.State.OFFLINE ? DOT_OFFLINE : DOT_UNKNOWN;
            dot.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));
        }

        // Power button: wake when offline, sleep when online and paired, pair when not paired
        ImageView power = parentView.findViewById(R.id.pc_power_button);
        if (power != null) {
            boolean shown = true;
            if (obj.details.state == ComputerDetails.State.OFFLINE) {
                setPowerButton(power, R.drawable.ic_pc_power, 0xFF97C459, 0xFF173404);
                power.setContentDescription(parentView.getContext().getString(R.string.pcview_menu_send_wol));
            }
            else if (obj.details.state == ComputerDetails.State.ONLINE
                    && obj.details.pairState != PairingManager.PairState.PAIRED) {
                setPowerButton(power, R.drawable.ic_lock, 0x1FFFFFFF, 0xFFD3D1C7);
                power.setContentDescription(parentView.getContext().getString(R.string.pcview_menu_pair_pc));
            }
            else if (obj.details.state == ComputerDetails.State.ONLINE && !obj.details.nvidiaServer) {
                setPowerButton(power, R.drawable.ic_pc_sleep, 0xFFFAC775, 0xFF633806);
                power.setContentDescription(parentView.getContext().getString(R.string.pcview_menu_sleep_pc));
            }
            else {
                // Still checking the PC, or a host without sleep support
                shown = false;
            }
            boolean active = shown && powerClickListener != null;
            power.setVisibility(active ? View.VISIBLE : View.INVISIBLE);
            if (active) {
                power.setOnClickListener(v -> powerClickListener.onPowerClick(obj));
                expandTouchArea(power);
            }
            else {
                // A reused card must not keep the old button's action or touch area
                power.setOnClickListener(null);
                power.setClickable(false);
                clearTouchArea(power);
            }
        }

        imgView.setImageResource(R.drawable.ic_computer);
        if (obj.details.state == ComputerDetails.State.ONLINE) {
            imgView.setAlpha(1.0f);
        }
        else {
            imgView.setAlpha(0.4f);
        }

        if (obj.details.state == ComputerDetails.State.UNKNOWN) {
            prgView.setVisibility(View.VISIBLE);
        }
        else {
            prgView.setVisibility(View.INVISIBLE);
        }

        txtView.setText(obj.details.name);
        if (obj.details.state == ComputerDetails.State.ONLINE) {
            txtView.setAlpha(1.0f);
        }
        else {
            txtView.setAlpha(0.4f);
        }

        if (obj.details.state == ComputerDetails.State.OFFLINE) {
            overlayView.setImageResource(R.drawable.ic_pc_offline);
            overlayView.setAlpha(0.4f);
            overlayView.setVisibility(View.VISIBLE);
        }
        // We must check if the status is exactly online and unpaired
        // to avoid colliding with the loading spinner when status is unknown
        else if (obj.details.state == ComputerDetails.State.ONLINE &&
                obj.details.pairState == PairingManager.PairState.NOT_PAIRED) {
            overlayView.setImageResource(R.drawable.ic_lock);
            overlayView.setAlpha(1.0f);
            overlayView.setVisibility(View.VISIBLE);
        }
        else {
            overlayView.setVisibility(View.GONE);
        }
    }
}
