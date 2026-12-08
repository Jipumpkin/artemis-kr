package com.limelight.utils;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.ActionProvider;
import android.view.ContextMenu;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.preferences.SettingsStyler;

import java.util.ArrayList;
import java.util.List;

/**
 * Long press menu of the PC and app lists, drawn like the settings screen: the title in the
 * accent color above a rounded card of rows. The activity builds and handles it with its usual
 * onCreateContextMenu / onContextItemSelected / onContextMenuClosed.
 */
public final class CardMenu {
    private CardMenu() {}

    /**
     * Opens the menu of the list item at this position on a long press.
     */
    public static void attach(Activity activity, AbsListView list) {
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            open(activity, view, position, id);
            return true;
        });
    }

    /**
     * Marks an item that removes or stops something, drawn in red.
     */
    public static void setDanger(MenuItem item) {
        if (item instanceof Item) {
            ((Item) item).danger = true;
        }
    }

    public static void open(Activity activity, View itemView, int position, long id) {
        Menu menu = new Menu();
        menu.context = activity;
        AdapterView.AdapterContextMenuInfo info = new AdapterView.AdapterContextMenuInfo(itemView, position, id);
        menu.info = info;
        activity.onCreateContextMenu(menu, itemView, info);
        List<Item> items = new ArrayList<>();
        for (Item item : menu.items) {
            if (item.visible) items.add(item);
        }
        if (items.isEmpty()) {
            activity.onContextMenuClosed(menu);
            return;
        }
        // Same order as the system menu: by order, then as added
        java.util.Collections.sort(items, (a, b) -> Integer.compare(a.order, b.order));

        Context context = activity;
        boolean dark = SettingsStyler.isDarkTheme(context);
        int accent = SettingsStyler.getAccentColor(context);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(context, 16), dp(context, 20), dp(context, 16), dp(context, 16));

        if (menu.headerTitle != null || menu.headerIcon != null) {
            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);
            header.setPadding(dp(context, 8), 0, dp(context, 8), dp(context, 12));
            if (menu.headerIcon != null) {
                ImageView icon = new ImageView(context);
                icon.setImageDrawable(menu.headerIcon);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(context, 28), dp(context, 28));
                params.setMarginEnd(dp(context, 12));
                header.addView(icon, params);
            }
            if (menu.headerTitle != null) {
                TextView title = new TextView(context);
                title.setText(menu.headerTitle);
                title.setTextColor(accent);
                title.setTypeface(Typeface.DEFAULT_BOLD);
                title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
                header.addView(title, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            }
            root.addView(header);
        }

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable cardBackground = new GradientDrawable();
        cardBackground.setColor(dark ? Color.argb(20, 255, 255, 255) : Color.argb(12, 0, 0, 0));
        cardBackground.setCornerRadius(dp(context, 16));
        card.setBackground(cardBackground);
        card.setClipToOutline(true);

        final AlertDialog[] dialog = new AlertDialog[1];
        final Item[] chosen = new Item[1];
        int dividerColor = dark ? Color.argb(22, 255, 255, 255) : Color.argb(20, 0, 0, 0);
        TypedValue ripple = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        for (int i = 0; i < items.size(); i++) {
            final Item item = items.get(i);
            if (i > 0) {
                View divider = new View(context);
                divider.setBackgroundColor(dividerColor);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1) / 2));
                params.setMarginStart(dp(context, 16));
                params.setMarginEnd(dp(context, 16));
                card.addView(divider, params);
            }
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(context, 52));
            row.setPadding(dp(context, 16), dp(context, 12), dp(context, 16), dp(context, 12));
            row.setBackgroundResource(ripple.resourceId);
            row.setEnabled(item.enabled);

            TextView text = new TextView(context);
            text.setText(item.title);
            text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            if (item.danger) {
                text.setTextColor(0xFFE5484D);
            } else {
                TypedValue primary = new TypedValue();
                if (context.getTheme().resolveAttribute(android.R.attr.textColorPrimary, primary, true)) {
                    text.setTextColor(androidx.core.content.ContextCompat.getColorStateList(context, primary.resourceId));
                }
            }
            if (!item.enabled) text.setAlpha(0.4f);
            row.addView(text, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));

            if (item.checkable) {
                ImageView check = new ImageView(context);
                check.setImageResource(R.drawable.ic_check);
                check.setImageTintList(android.content.res.ColorStateList.valueOf(accent));
                check.setVisibility(item.checked ? View.VISIBLE : View.INVISIBLE);
                row.addView(check, new LinearLayout.LayoutParams(dp(context, 22), dp(context, 22)));
            }

            row.setOnClickListener(v -> {
                chosen[0] = item;
                if (dialog[0] != null) dialog[0].dismiss();
            });
            card.addView(row);
        }
        root.addView(card);

        ScrollView scroll = new ScrollView(context);
        scroll.addView(root);

        dialog[0] = new AlertDialog.Builder(activity).setView(scroll).create();
        dialog[0].setOnDismissListener(d -> {
            // Like the system menu: the chosen item first, then the menu closes
            if (chosen[0] != null) {
                Item item = chosen[0];
                if (item.clickListener == null || !item.clickListener.onMenuItemClick(item)) {
                    activity.onContextItemSelected(item);
                }
            }
            activity.onContextMenuClosed(menu);
        });
        dialog[0].show();
    }

    private static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    private static final class Menu implements ContextMenu {
        final List<Item> items = new ArrayList<>();
        CharSequence headerTitle;
        Drawable headerIcon;
        ContextMenuInfo info;
        Context context;

        private Item addItem(int groupId, int itemId, int order, CharSequence title) {
            Item item = new Item(this, groupId, itemId, order, title);
            items.add(item);
            return item;
        }

        @Override public MenuItem add(CharSequence title) { return addItem(0, 0, 0, title); }
        @Override public MenuItem add(int titleRes) { return addItem(0, 0, 0, string(titleRes)); }
        @Override public MenuItem add(int groupId, int itemId, int order, CharSequence title) { return addItem(groupId, itemId, order, title); }
        @Override public MenuItem add(int groupId, int itemId, int order, int titleRes) { return addItem(groupId, itemId, order, string(titleRes)); }
        @Override public SubMenu addSubMenu(CharSequence title) { throw new UnsupportedOperationException(); }
        @Override public SubMenu addSubMenu(int titleRes) { throw new UnsupportedOperationException(); }
        @Override public SubMenu addSubMenu(int groupId, int itemId, int order, CharSequence title) { throw new UnsupportedOperationException(); }
        @Override public SubMenu addSubMenu(int groupId, int itemId, int order, int titleRes) { throw new UnsupportedOperationException(); }
        @Override public int addIntentOptions(int groupId, int itemId, int order, ComponentName caller, Intent[] specifics, Intent intent, int flags, MenuItem[] outSpecificItems) { return 0; }
        @Override public void removeItem(int id) { for (java.util.Iterator<Item> it = items.iterator(); it.hasNext(); ) if (it.next().id == id) it.remove(); }
        @Override public void removeGroup(int groupId) { for (java.util.Iterator<Item> it = items.iterator(); it.hasNext(); ) if (it.next().groupId == groupId) it.remove(); }
        @Override public void clear() { items.clear(); }
        @Override public void setGroupCheckable(int group, boolean checkable, boolean exclusive) { for (Item i : items) if (i.groupId == group) i.checkable = checkable; }
        @Override public void setGroupVisible(int group, boolean visible) { for (Item i : items) if (i.groupId == group) i.visible = visible; }
        @Override public void setGroupEnabled(int group, boolean enabled) { for (Item i : items) if (i.groupId == group) i.enabled = enabled; }
        @Override public boolean hasVisibleItems() { for (Item i : items) if (i.visible) return true; return false; }
        @Override public MenuItem findItem(int id) { for (Item i : items) if (i.id == id) return i; return null; }
        @Override public int size() { return items.size(); }
        @Override public MenuItem getItem(int index) { return items.get(index); }
        @Override public void close() {}
        @Override public boolean performShortcut(int keyCode, KeyEvent event, int flags) { return false; }
        @Override public boolean isShortcutKey(int keyCode, KeyEvent event) { return false; }
        @Override public boolean performIdentifierAction(int id, int flags) { return false; }
        @Override public void setQwertyMode(boolean isQwerty) {}

        @Override public ContextMenu setHeaderTitle(int titleRes) { headerTitle = string(titleRes); return this; }
        @Override public ContextMenu setHeaderTitle(CharSequence title) { headerTitle = title; return this; }
        @Override public ContextMenu setHeaderIcon(int iconRes) { headerIcon = context != null ? androidx.core.content.ContextCompat.getDrawable(context, iconRes) : null; return this; }
        @Override public ContextMenu setHeaderIcon(Drawable icon) { headerIcon = icon; return this; }
        @Override public ContextMenu setHeaderView(View view) { return this; }
        @Override public void clearHeader() { headerTitle = null; headerIcon = null; }

        private CharSequence string(int res) {
            return context != null ? context.getString(res) : null;
        }
    }

    private static final class Item implements MenuItem {
        final Menu menu;
        final int groupId;
        final int id;
        final int order;
        CharSequence title;
        boolean checkable, checked, visible = true, enabled = true, danger;
        Drawable icon;
        Intent intent;
        OnMenuItemClickListener clickListener;

        Item(Menu menu, int groupId, int id, int order, CharSequence title) {
            this.menu = menu;
            this.groupId = groupId;
            this.id = id;
            this.order = order;
            this.title = title;
        }

        @Override public int getItemId() { return id; }
        @Override public int getGroupId() { return groupId; }
        @Override public int getOrder() { return order; }
        @Override public MenuItem setTitle(CharSequence title) { this.title = title; return this; }
        @Override public MenuItem setTitle(int title) { this.title = menu.string(title); return this; }
        @Override public CharSequence getTitle() { return title; }
        @Override public MenuItem setTitleCondensed(CharSequence title) { return this; }
        @Override public CharSequence getTitleCondensed() { return title; }
        @Override public MenuItem setIcon(Drawable icon) { this.icon = icon; return this; }
        @Override public MenuItem setIcon(int iconRes) { return this; }
        @Override public Drawable getIcon() { return icon; }
        @Override public MenuItem setIntent(Intent intent) { this.intent = intent; return this; }
        @Override public Intent getIntent() { return intent; }
        @Override public MenuItem setShortcut(char numericChar, char alphaChar) { return this; }
        @Override public MenuItem setNumericShortcut(char numericChar) { return this; }
        @Override public char getNumericShortcut() { return 0; }
        @Override public MenuItem setAlphabeticShortcut(char alphaChar) { return this; }
        @Override public char getAlphabeticShortcut() { return 0; }
        @Override public MenuItem setCheckable(boolean checkable) { this.checkable = checkable; return this; }
        @Override public boolean isCheckable() { return checkable; }
        @Override public MenuItem setChecked(boolean checked) { this.checked = checked; return this; }
        @Override public boolean isChecked() { return checked; }
        @Override public MenuItem setVisible(boolean visible) { this.visible = visible; return this; }
        @Override public boolean isVisible() { return visible; }
        @Override public MenuItem setEnabled(boolean enabled) { this.enabled = enabled; return this; }
        @Override public boolean isEnabled() { return enabled; }
        @Override public boolean hasSubMenu() { return false; }
        @Override public SubMenu getSubMenu() { return null; }
        @Override public MenuItem setOnMenuItemClickListener(OnMenuItemClickListener listener) { clickListener = listener; return this; }
        @Override public ContextMenu.ContextMenuInfo getMenuInfo() { return menu.info; }
        @Override public void setShowAsAction(int actionEnum) {}
        @Override public MenuItem setShowAsActionFlags(int actionEnum) { return this; }
        @Override public MenuItem setActionView(View view) { return this; }
        @Override public MenuItem setActionView(int resId) { return this; }
        @Override public View getActionView() { return null; }
        @Override public MenuItem setActionProvider(ActionProvider actionProvider) { return this; }
        @Override public ActionProvider getActionProvider() { return null; }
        @Override public boolean expandActionView() { return false; }
        @Override public boolean collapseActionView() { return false; }
        @Override public boolean isActionViewExpanded() { return false; }
        @Override public MenuItem setOnActionExpandListener(OnActionExpandListener listener) { return this; }
    }
}
