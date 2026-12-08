package com.limelight.grid;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.limelight.R;

import java.util.ArrayList;

public abstract class GenericGridAdapter<T> extends BaseAdapter {
    protected final Context context;
    private int layoutId;
    final ArrayList<T> itemList = new ArrayList<>();
    private final LayoutInflater inflater;

    GenericGridAdapter(Context context, int layoutId) {
        this.context = context;
        this.layoutId = layoutId;

        this.inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
    }

    void setLayoutId(int layoutId) {
        if (layoutId != this.layoutId) {
            this.layoutId = layoutId;

            // Force the view to be redrawn with the new layout
            notifyDataSetInvalidated();
        }
    }

    public void clear() {
        itemList.clear();
    }

    @Override
    public int getCount() {
        return itemList.size();
    }

    @Override
    public Object getItem(int i) {
        return itemList.get(i);
    }

    @Override
    public long getItemId(int i) {
        return i;
    }

    /**
     * The more button of an item, which opens the same menu as a long press.
     */
    public interface OnMoreClickListener {
        void onMoreClick(View itemView, int position);
    }

    private OnMoreClickListener moreClickListener;

    public void setOnMoreClickListener(OnMoreClickListener listener) {
        moreClickListener = listener;
        notifyDataSetChanged();
    }

    /**
     * Lets the small more button take touches a bit around it too, without making it look bigger.
     */
    private static void expandTouchArea(final View button) {
        button.post(() -> {
            if (!(button.getParent() instanceof View) || button.getVisibility() != View.VISIBLE) {
                return;
            }
            View parent = (View) button.getParent();
            int extra = Math.round(12 * button.getResources().getDisplayMetrics().density);
            android.graphics.Rect area = new android.graphics.Rect();
            button.getHitRect(area);
            area.inset(-extra, -extra);
            parent.setTouchDelegate(new android.view.TouchDelegate(area, button));
        });
    }

    public abstract void populateView(View parentView, ImageView imgView, RelativeLayout gridMask, ProgressBar prgView, TextView txtView, ImageView overlayView, T obj);

    @Override
    public View getView(int i, View convertView, ViewGroup viewGroup) {
        if (convertView == null) {
            convertView = inflater.inflate(layoutId, viewGroup, false);
        }

        ImageView imgView = convertView.findViewById(R.id.grid_image);
        RelativeLayout gridMask = convertView.findViewById(R.id.grid_mask);
        ImageView overlayView = convertView.findViewById(R.id.grid_overlay);
        TextView txtView = convertView.findViewById(R.id.grid_text);
        ProgressBar prgView = convertView.findViewById(R.id.grid_spinner);

        populateView(convertView, imgView, gridMask, prgView, txtView, overlayView, itemList.get(i));

        View more = convertView.findViewById(R.id.grid_more);
        if (more != null) {
            final View itemView = convertView;
            final int position = i;
            more.setVisibility(moreClickListener != null ? View.VISIBLE : View.GONE);
            more.setOnClickListener(v -> {
                if (moreClickListener != null) moreClickListener.onMoreClick(itemView, position);
            });
            expandTouchArea(more);
        }

        return convertView;
    }
}
