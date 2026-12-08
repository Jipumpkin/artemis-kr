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
    protected static void expandTouchArea(final View button) {
        button.post(() -> {
            if (!(button.getParent() instanceof View) || button.getVisibility() != View.VISIBLE) {
                return;
            }
            View parent = (View) button.getParent();
            int extra = Math.round(12 * button.getResources().getDisplayMetrics().density);
            android.graphics.Rect area = new android.graphics.Rect();
            button.getHitRect(area);
            area.inset(-extra, -extra);
            // A parent holds one delegate, so the buttons of a row share one that asks each
            Object tag = parent.getTag(R.id.grid_more);
            SharedTouchDelegate shared;
            if (tag instanceof SharedTouchDelegate) {
                shared = (SharedTouchDelegate) tag;
            } else {
                shared = new SharedTouchDelegate(parent);
                parent.setTag(R.id.grid_more, shared);
            }
            shared.put(button, new android.view.TouchDelegate(area, button));
            parent.setTouchDelegate(shared);
        });
    }

    /**
     * Drops the bigger touch area of a button that is hidden now (views are reused).
     */
    protected static void clearTouchArea(final View button) {
        if (button.getParent() instanceof View) {
            Object tag = ((View) button.getParent()).getTag(R.id.grid_more);
            if (tag instanceof SharedTouchDelegate) {
                ((SharedTouchDelegate) tag).remove(button);
            }
        }
    }

    private static final class SharedTouchDelegate extends android.view.TouchDelegate {
        private final java.util.Map<View, android.view.TouchDelegate> delegates = new java.util.HashMap<>();

        SharedTouchDelegate(View parent) {
            super(new android.graphics.Rect(), parent);
        }

        void put(View button, android.view.TouchDelegate delegate) {
            delegates.put(button, delegate);
        }

        void remove(View button) {
            delegates.remove(button);
        }

        @Override
        public boolean onTouchEvent(@androidx.annotation.NonNull android.view.MotionEvent event) {
            boolean handled = false;
            for (android.view.TouchDelegate delegate : delegates.values()) {
                // Each one only acts on a touch that started in its own area
                android.view.MotionEvent copy = android.view.MotionEvent.obtain(event);
                handled |= delegate.onTouchEvent(copy);
                copy.recycle();
            }
            return handled;
        }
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
