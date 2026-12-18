package dev.v5ati5h.dynamicli.utils;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;

/**
 * RecyclerView adapter that inflates custom Android/Material XML item layouts
 * via DynamicLayoutInflator, binds JSON fields to matching view IDs, and dispatches
 * item & child-view click events back to MIT App Inventor.
 */
public class DynamicRecyclerAdapter extends RecyclerView.Adapter<DynamicRecyclerAdapter.Holder> {

    public interface OnItemClickListener {
        void onItemClick(String recyclerId, int position, String clickedViewId, String itemJson);
    }

    private final Context context;
    private final String recyclerId;
    private final String itemXmlSource;
    private final JSONArray items;
    private final OnItemClickListener clickListener;

    public DynamicRecyclerAdapter(Context context, String recyclerId, String itemXmlSource,
            JSONArray items, OnItemClickListener clickListener) {
        this.context = context;
        this.recyclerId = recyclerId;
        this.itemXmlSource = itemXmlSource;
        this.items = items != null ? items : new JSONArray();
        this.clickListener = clickListener;
    }

    public static void setup(RecyclerView recyclerView, Context context, String recyclerId,
            String itemXmlSource, String jsonData, int spanCount, OnItemClickListener listener)
            throws JSONException {
        JSONArray array;
        String trimmed = jsonData != null ? jsonData.trim() : "[]";
        if (trimmed.isEmpty()) {
            array = new JSONArray();
        } else if (trimmed.startsWith("[")) {
            array = new JSONArray(trimmed);
        } else {
            // Allow comma-separated list of strings as a convenience
            array = new JSONArray();
            for (String part : trimmed.split(",")) {
                JSONObject obj = new JSONObject();
                obj.put("title", part.trim());
                array.put(obj);
            }
        }

        if (spanCount > 1) {
            recyclerView.setLayoutManager(new GridLayoutManager(context, spanCount));
        } else {
            recyclerView.setLayoutManager(new LinearLayoutManager(context));
        }
        recyclerView.setAdapter(new DynamicRecyclerAdapter(context, recyclerId, itemXmlSource, array, listener));
    }

    public static void clear(RecyclerView recyclerView) {
        recyclerView.setAdapter(null);
    }

    /**
     * Fallback population when RecyclerView fell back to a ScrollView (e.g. in environments
     * where AndroidX AAR resources are not compiled into the host APK).
     */
    public static void setupFallback(ScrollView scrollView, Context context, final String recyclerId,
            String itemXmlSource, String jsonData, int spanCount, final OnItemClickListener listener)
            throws JSONException {
        JSONArray array;
        String trimmed = jsonData != null ? jsonData.trim() : "[]";
        if (trimmed.isEmpty()) {
            array = new JSONArray();
        } else if (trimmed.startsWith("[")) {
            array = new JSONArray(trimmed);
        } else {
            array = new JSONArray();
            for (String part : trimmed.split(",")) {
                JSONObject obj = new JSONObject();
                obj.put("title", part.trim());
                array.put(obj);
            }
        }

        scrollView.removeAllViews();
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        scrollView.addView(list);

        int cols = Math.max(1, spanCount);
        LinearLayout currentRow = null;
        for (int i = 0; i < array.length(); i++) {
            final int pos = i;
            if (cols > 1 && i % cols == 0) {
                currentRow = new LinearLayout(context);
                currentRow.setOrientation(LinearLayout.HORIZONTAL);
                currentRow.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                list.addView(currentRow);
            }

            ViewGroup rowParent = cols > 1 ? currentRow : list;
            FrameLayout wrapper = new FrameLayout(context);
            LinearLayout.LayoutParams lp = cols > 1
                    ? new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    : new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wrapper.setLayoutParams(lp);
            DynamicLayoutInflator.inflateName(context, itemXmlSource, wrapper, null);
            rowParent.addView(wrapper);

            Object rawItem = array.opt(i);
            final JSONObject itemObj;
            if (rawItem instanceof JSONObject) {
                itemObj = (JSONObject) rawItem;
            } else {
                itemObj = new JSONObject();
                itemObj.put("title", rawItem != null ? rawItem.toString() : "");
            }
            final String itemJson = itemObj.toString();

            Iterator<String> keys = itemObj.keys();
            while (keys.hasNext()) {
                final String key = keys.next();
                View target = DynamicLayoutInflator.findViewByIdString(wrapper, key);
                if (target == null) continue;
                Object val = itemObj.opt(key);
                if (target instanceof CompoundButton && val instanceof Boolean) {
                    ((CompoundButton) target).setChecked((Boolean) val);
                } else if (target instanceof ProgressBar && val instanceof Number) {
                    ((ProgressBar) target).setProgress(((Number) val).intValue());
                } else if (target instanceof TextView) {
                    ((TextView) target).setText(val != null ? val.toString() : "");
                }
                target.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (listener != null) {
                            listener.onItemClick(recyclerId, pos, key, itemJson);
                        }
                    }
                });
            }

            wrapper.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) {
                        listener.onItemClick(recyclerId, pos, "item", itemJson);
                    }
                }
            });
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        FrameLayout wrapper = new FrameLayout(context);
        wrapper.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        View inflated = DynamicLayoutInflator.inflateName(context, itemXmlSource, wrapper, null);
        if (inflated != null && inflated.getLayoutParams() != null) {
            wrapper.setLayoutParams(new RecyclerView.LayoutParams(
                    inflated.getLayoutParams().width,
                    inflated.getLayoutParams().height));
        }
        return new Holder(wrapper);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Object rawItem = items.opt(position);
        final JSONObject itemObj;
        if (rawItem instanceof JSONObject) {
            itemObj = (JSONObject) rawItem;
        } else {
            itemObj = new JSONObject();
            try {
                itemObj.put("title", rawItem != null ? rawItem.toString() : "");
            } catch (JSONException ignored) {
            }
        }

        final String itemJson = itemObj.toString();

        // Bind every JSON key to the matching view id inside the inflated item layout
        Iterator<String> keys = itemObj.keys();
        while (keys.hasNext()) {
            final String key = keys.next();
            View target = DynamicLayoutInflator.findViewByIdString(holder.itemView, key);
            if (target == null) continue;

            Object val = itemObj.opt(key);
            if (target instanceof CompoundButton && val instanceof Boolean) {
                ((CompoundButton) target).setChecked((Boolean) val);
            } else if (target instanceof ProgressBar && val instanceof Number) {
                ((ProgressBar) target).setProgress(((Number) val).intValue());
            } else if (target instanceof TextView) {
                ((TextView) target).setText(val != null ? val.toString() : "");
            }

            // Also forward clicks on bound child views
            target.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (clickListener != null) {
                        int pos = holder.getAdapterPosition();
                        if (pos != RecyclerView.NO_POSITION) {
                            clickListener.onItemClick(recyclerId, pos, key, itemJson);
                        }
                    }
                }
            });
        }

        // Forward click on the root item container
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (clickListener != null) {
                    int pos = holder.getAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) {
                        clickListener.onItemClick(recyclerId, pos, "item", itemJson);
                    }
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.length();
    }

    static class Holder extends RecyclerView.ViewHolder {
        Holder(@NonNull View itemView) {
            super(itemView);
        }
    }
}
