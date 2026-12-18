package dev.v5ati5h.dynamicli;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.google.appinventor.components.annotations.Extension;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.SimpleFunction;
import com.google.appinventor.components.runtime.AndroidNonvisibleComponent;
import com.google.appinventor.components.runtime.AndroidViewComponent;
import com.google.appinventor.components.runtime.ComponentContainer;
import com.google.appinventor.components.runtime.EventDispatcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import dev.v5ati5h.dynamicli.utils.DynamicLayoutInflator;
import dev.v5ati5h.dynamicli.utils.DynamicRecyclerAdapter;

@Extension(
    description = "Dynamically inflate Android XML layouts (Native Android & Material Components) inside MIT App Inventor visible containers with full click and input event handling."
    + "Extension by [v5ati5h](https://github.com/V5ati5h) - "
    + "[YouTube](https://www.youtube.com/@V5ati5h) - ",
    icon = "icon.png"
)
public class DynamicLI extends AndroidNonvisibleComponent implements DynamicLayoutInflator.EventListener {

    private final Context context;
    private final Activity activity;
    private final Handler mainHandler;
    private ViewGroup viewGroup;
    private View rootView;

    public DynamicLI(ComponentContainer container) {
        super(container.$form());
        this.context = container.$context();
        this.activity = container.$form();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    @SimpleFunction(description = "Load an Android XML layout from raw XML text, an asset filename, a file path, or an HTTP/HTTPS URL into a visible App Inventor container (such as HorizontalArrangement or VerticalArrangement).")
    public void LoadXml(AndroidViewComponent container, final String xmlSource) {
        if (container == null || !(container.getView() instanceof ViewGroup)) {
            OnError("Target component must be a visible App Inventor container (Arrangement).");
            return;
        }
        if (xmlSource == null || xmlSource.trim().isEmpty()) {
            OnError("XML source cannot be empty.");
            return;
        }

        final ViewGroup targetGroup = (ViewGroup) container.getView();
        this.viewGroup = targetGroup;
        final String trimmed = xmlSource.trim();

        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        final String fetchedXml = fetchUrl(trimmed);
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                inflateIntoContainer(targetGroup, fetchedXml, trimmed);
                            }
                        });
                    } catch (final Exception e) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                OnError("Failed to fetch XML URL: " + e.getMessage());
                            }
                        });
                    }
                }
            }).start();
        } else {
            inflateIntoContainer(targetGroup, trimmed, trimmed.startsWith("<") ? "inline" : trimmed);
        }
    }

    private void inflateIntoContainer(ViewGroup targetGroup, String xmlSource, String sourceLabel) {
        try {
            targetGroup.removeAllViews();
            rootView = DynamicLayoutInflator.inflateName(this.context, xmlSource, targetGroup, this);
            if (rootView != null) {
                OnLayoutInflated(sourceLabel);
            }
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            OnError(msg);
        }
    }

    private String fetchUrl(String urlString) throws IOException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code);
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            return sb.toString();
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    @SimpleFunction(description = "Clear all inflated views from the given visible App Inventor container.")
    public void ClearContainer(AndroidViewComponent container) {
        if (container == null || !(container.getView() instanceof ViewGroup)) {
            OnError("Target component must be a visible App Inventor container (Arrangement).");
            return;
        }
        ((ViewGroup) container.getView()).removeAllViews();
        if (container.getView() == this.viewGroup) {
            this.rootView = null;
        }
    }

    @SimpleFunction(description = "Get the inflated Android View object by its XML id (e.g. 'btnSubmit' or '@+id/btnSubmit').")
    public Object GetView(String id) {
        return findView(id);
    }

    @SimpleFunction(description = "Set the text of an inflated TextView, Button, MaterialButton, or EditText by its XML id.")
    public void SetText(String id, String text) {
        View v = findView(id);
        if (v instanceof TextView) {
            ((TextView) v).setText(text);
        }
    }

    @SimpleFunction(description = "Get the current text of an inflated TextView, Button, MaterialButton, or EditText by its XML id.")
    public String GetText(String id) {
        View v = findView(id);
        if (v instanceof TextView) {
            CharSequence cs = ((TextView) v).getText();
            return cs != null ? cs.toString() : "";
        }
        return "";
    }

    @SimpleFunction(description = "Set the visibility of an inflated view by its XML id ('visible', 'invisible', or 'gone').")
    public void SetVisibility(String id, String visibility) {
        View v = findView(id);
        if (v == null || visibility == null) return;
        String lower = visibility.trim().toLowerCase();
        if ("gone".equals(lower)) {
            v.setVisibility(View.GONE);
        } else if ("invisible".equals(lower)) {
            v.setVisibility(View.INVISIBLE);
        } else {
            v.setVisibility(View.VISIBLE);
        }
    }

    @SimpleFunction(description = "Enable or disable an inflated view by its XML id.")
    public void SetEnabled(String id, boolean enabled) {
        View v = findView(id);
        if (v != null) {
            v.setEnabled(enabled);
        }
    }

    @SimpleFunction(description = "Set the checked state of an inflated CheckBox, Switch, SwitchMaterial, RadioButton, or ToggleButton by its XML id.")
    public void SetChecked(String id, boolean checked) {
        View v = findView(id);
        if (v instanceof CompoundButton) {
            ((CompoundButton) v).setChecked(checked);
        }
    }

    @SimpleFunction(description = "Return whether an inflated CheckBox, Switch, SwitchMaterial, RadioButton, or ToggleButton is checked.")
    public boolean IsChecked(String id) {
        View v = findView(id);
        if (v instanceof CompoundButton) {
            return ((CompoundButton) v).isChecked();
        }
        return false;
    }

    @SimpleFunction(description = "Set the progress of an inflated ProgressBar or SeekBar by its XML id.")
    public void SetProgress(String id, int progress) {
        View v = findView(id);
        if (v instanceof ProgressBar) {
            ((ProgressBar) v).setProgress(progress);
        }
    }

    @SimpleFunction(description = "Get the progress of an inflated ProgressBar or SeekBar by its XML id.")
    public int GetProgress(String id) {
        View v = findView(id);
        if (v instanceof ProgressBar) {
            return ((ProgressBar) v).getProgress();
        }
        return 0;
    }

    @SimpleFunction(description = "Set the background color of an inflated view by its XML id using an App Inventor color block.")
    public void SetBackgroundColor(String id, int color) {
        View v = findView(id);
        if (v != null) {
            v.setBackgroundColor(color);
        }
    }

    @SimpleFunction(description = "Set the text color of an inflated TextView, Button, or EditText by its XML id using an App Inventor color block.")
    public void SetTextColor(String id, int color) {
        View v = findView(id);
        if (v instanceof TextView) {
            ((TextView) v).setTextColor(color);
        }
    }

    @SimpleFunction(description = "Load an image from App Inventor assets into an inflated ImageView by its XML id.")
    public void SetImageFromAsset(String id, String assetName) {
        View v = findView(id);
        if (v instanceof ImageView && assetName != null) {
            try (InputStream is = this.context.getAssets().open(assetName)) {
                Drawable d = Drawable.createFromStream(is, null);
                ((ImageView) v).setImageDrawable(d);
            } catch (IOException e) {
                OnError("Failed to load image asset '" + assetName + "': " + e.getMessage());
            }
        }
    }

    @SimpleFunction(description = "Populate an inflated RecyclerView with a custom item XML layout (raw XML, asset filename, or file path) and a JSON array of item objects. Use spanCount <= 1 for a vertical list or > 1 for a grid.")
    public void SetRecyclerViewItems(final String recyclerViewId, String itemXmlSource, String jsonItems, int spanCount) {
        View v = findView(recyclerViewId);
        if (v == null) {
            OnError("RecyclerView not found for id: " + recyclerViewId);
            return;
        }
        DynamicRecyclerAdapter.OnItemClickListener clickCb = new DynamicRecyclerAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(final String recId, final int position,
                    final String clickedViewId, final String itemJson) {
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        OnRecyclerItemClick(recId, position, clickedViewId, itemJson);
                    }
                });
            }
        };
        try {
            if (v instanceof RecyclerView) {
                DynamicRecyclerAdapter.setup(
                        (RecyclerView) v, this.context, recyclerViewId,
                        itemXmlSource, jsonItems, spanCount, clickCb);
            } else if (v instanceof ScrollView) {
                DynamicRecyclerAdapter.setupFallback(
                        (ScrollView) v, this.context, recyclerViewId,
                        itemXmlSource, jsonItems, spanCount, clickCb);
            } else {
                OnError("View '" + recyclerViewId + "' is not a RecyclerView.");
            }
        } catch (Throwable t) {
            OnError("RecyclerView setup failed: " + t.getMessage());
        }
    }

    @SimpleFunction(description = "Clear all items from an inflated RecyclerView by its XML id.")
    public void ClearRecyclerView(String recyclerViewId) {
        View v = findView(recyclerViewId);
        try {
            if (v instanceof RecyclerView) {
                DynamicRecyclerAdapter.clear((RecyclerView) v);
            } else if (v instanceof ScrollView) {
                ((ScrollView) v).removeAllViews();
            }
        } catch (Throwable t) {
            OnError("Failed to clear RecyclerView: " + t.getMessage());
        }
    }

    private View findView(String id) {
        if (id == null) return null;
        if (viewGroup != null) {
            View v = DynamicLayoutInflator.findViewByIdString(viewGroup, id);
            if (v != null) return v;
        }
        if (rootView != null) {
            return DynamicLayoutInflator.findViewByIdString(rootView, id);
        }
        return null;
    }

    // --- EventListener callbacks ---

    @Override
    public void onViewClick(final String id, View view) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnClick(id);
            }
        });
    }

    @Override
    public void onViewLongClick(final String id, View view) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnLongClick(id);
            }
        });
    }

    @Override
    public void onTextChanged(final String id, final String text) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnTextChanged(id, text);
            }
        });
    }

    @Override
    public void onCheckedChanged(final String id, final boolean isChecked) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnCheckedChanged(id, isChecked);
            }
        });
    }

    @Override
    public void onSeekBarChanged(final String id, final int progress, final boolean fromUser) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnSeekBarChanged(id, progress, fromUser);
            }
        });
    }

    @Override
    public void onSliderChanged(final String id, final float value, final boolean fromUser) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnSliderChanged(id, value, fromUser);
            }
        });
    }

    @Override
    public void onError(final String message) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                OnError(message);
            }
        });
    }

    // --- App Inventor Events ---

    @SimpleEvent(description = "Triggered when an XML layout finishes inflating into the target container.")
    public void OnLayoutInflated(String source) {
        EventDispatcher.dispatchEvent(this, "OnLayoutInflated", source);
    }

    @SimpleEvent(description = "Triggered when an inflated view with an id or clickable/onClick attribute is clicked.")
    public void OnClick(String id) {
        EventDispatcher.dispatchEvent(this, "OnClick", id);
    }

    @SimpleEvent(description = "Triggered when an inflated view with an id or clickable/onClick attribute is long-clicked.")
    public void OnLongClick(String id) {
        EventDispatcher.dispatchEvent(this, "OnLongClick", id);
    }

    @SimpleEvent(description = "Triggered when text changes inside an inflated EditText or TextInputEditText.")
    public void OnTextChanged(String id, String text) {
        EventDispatcher.dispatchEvent(this, "OnTextChanged", id, text);
    }

    @SimpleEvent(description = "Triggered when a CheckBox, Switch, SwitchMaterial, RadioButton, or ToggleButton changes checked state.")
    public void OnCheckedChanged(String id, boolean isChecked) {
        EventDispatcher.dispatchEvent(this, "OnCheckedChanged", id, isChecked);
    }

    @SimpleEvent(description = "Triggered when an inflated SeekBar progress changes.")
    public void OnSeekBarChanged(String id, int progress, boolean fromUser) {
        EventDispatcher.dispatchEvent(this, "OnSeekBarChanged", id, progress, fromUser);
    }

    @SimpleEvent(description = "Triggered when an inflated Material Slider value changes.")
    public void OnSliderChanged(String id, float value, boolean fromUser) {
        EventDispatcher.dispatchEvent(this, "OnSliderChanged", id, value, fromUser);
    }

    @SimpleEvent(description = "Triggered when an item or bound child view inside an inflated RecyclerView is clicked.")
    public void OnRecyclerItemClick(String recyclerId, int position, String itemId, String itemJson) {
        EventDispatcher.dispatchEvent(this, "OnRecyclerItemClick", recyclerId, position, itemId, itemJson);
    }

    @SimpleEvent(description = "Triggered when an error occurs while loading, parsing, or inflating XML.")
    public void OnError(String error) {
        EventDispatcher.dispatchEvent(this, "OnError", error);
    }
}
