package dev.v5ati5h.dynamicli.utils;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.RelativeLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import org.w3c.dom.Document;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

/**
 * Inflates Android XML layouts dynamically at runtime, supporting native Android views,
 * AndroidX / Material Components, and MIT App Inventor event callbacks.
 */
public class DynamicLayoutInflator {

    private static final String TAG = "DynamicLayoutInflator";
    public static final int NO_LAYOUT_RULE = -999;
    public static final String[] CORNERS = { "TopLeft", "TopRight", "BottomRight", "BottomLeft" };
    public static int highestIdNumberUsed = 1234567;

    public interface EventListener {
        void onViewClick(String id, View view);

        void onViewLongClick(String id, View view);

        void onTextChanged(String id, String text);

        void onCheckedChanged(String id, boolean isChecked);

        void onSeekBarChanged(String id, int progress, boolean fromUser);

        void onSliderChanged(String id, float value, boolean fromUser);

        void onError(String message);
    }

    public interface ViewParamRunnable {
        void apply(View view, String value, ViewGroup parent, Map<String, String> attrs);
    }

    public interface ImageLoader {
        void loadImage(ImageView view, String url);

        void loadRoundedImage(ImageView view, String url, int radius);
    }

    public static Map<String, ViewParamRunnable> viewRunnables;
    private static ImageLoader imageLoader = null;

    private static final Map<String, String> CLASS_ALIASES = initClassAliases();
    private static final Map<String, Class<?>> DIRECT_CLASSES = initDirectClasses();
    private static final Map<String, String> FALLBACK_CLASSES = initFallbackClasses();

    private static Map<String, Class<?>> initDirectClasses() {
        Map<String, Class<?>> m = new HashMap<>();
        try {
            m.put("CardView", androidx.cardview.widget.CardView.class);
            m.put("androidx.cardview.widget.CardView", androidx.cardview.widget.CardView.class);
        } catch (Throwable ignored) {}
        try {
            m.put("RecyclerView", androidx.recyclerview.widget.RecyclerView.class);
            m.put("androidx.recyclerview.widget.RecyclerView", androidx.recyclerview.widget.RecyclerView.class);
        } catch (Throwable ignored) {}
        try {
            m.put("MaterialButton", com.google.android.material.button.MaterialButton.class);
            m.put("com.google.android.material.button.MaterialButton", com.google.android.material.button.MaterialButton.class);
            m.put("MaterialCardView", com.google.android.material.card.MaterialCardView.class);
            m.put("com.google.android.material.card.MaterialCardView", com.google.android.material.card.MaterialCardView.class);
            m.put("TextInputLayout", com.google.android.material.textfield.TextInputLayout.class);
            m.put("com.google.android.material.textfield.TextInputLayout", com.google.android.material.textfield.TextInputLayout.class);
            m.put("TextInputEditText", com.google.android.material.textfield.TextInputEditText.class);
            m.put("com.google.android.material.textfield.TextInputEditText", com.google.android.material.textfield.TextInputEditText.class);
            m.put("FloatingActionButton", com.google.android.material.floatingactionbutton.FloatingActionButton.class);
            m.put("com.google.android.material.floatingactionbutton.FloatingActionButton", com.google.android.material.floatingactionbutton.FloatingActionButton.class);
            m.put("Chip", com.google.android.material.chip.Chip.class);
            m.put("com.google.android.material.chip.Chip", com.google.android.material.chip.Chip.class);
            m.put("ChipGroup", com.google.android.material.chip.ChipGroup.class);
            m.put("com.google.android.material.chip.ChipGroup", com.google.android.material.chip.ChipGroup.class);
            m.put("TabLayout", com.google.android.material.tabs.TabLayout.class);
            m.put("com.google.android.material.tabs.TabLayout", com.google.android.material.tabs.TabLayout.class);
            m.put("BottomNavigationView", com.google.android.material.bottomnavigation.BottomNavigationView.class);
            m.put("com.google.android.material.bottomnavigation.BottomNavigationView", com.google.android.material.bottomnavigation.BottomNavigationView.class);
        } catch (Throwable ignored) {}
        try {
            m.put("NestedScrollView", androidx.core.widget.NestedScrollView.class);
            m.put("androidx.core.widget.NestedScrollView", androidx.core.widget.NestedScrollView.class);
        } catch (Throwable ignored) {}
        return m;
    }

    private static Map<String, String> initFallbackClasses() {
        Map<String, String> m = new HashMap<>();
        m.put("MaterialButton", "android.widget.Button");
        m.put("MaterialCardView", "android.widget.FrameLayout");
        m.put("CardView", "android.widget.FrameLayout");
        m.put("MaterialTextView", "android.widget.TextView");
        m.put("TextInputLayout", "android.widget.LinearLayout");
        m.put("TextInputEditText", "android.widget.EditText");
        m.put("MaterialCheckBox", "android.widget.CheckBox");
        m.put("MaterialRadioButton", "android.widget.RadioButton");
        m.put("SwitchMaterial", "android.widget.Switch");
        m.put("FloatingActionButton", "android.widget.ImageButton");
        m.put("ExtendedFloatingActionButton", "android.widget.Button");
        m.put("Chip", "android.widget.Button");
        m.put("ChipGroup", "android.widget.LinearLayout");
        m.put("Slider", "android.widget.SeekBar");
        m.put("NestedScrollView", "android.widget.ScrollView");
        m.put("RecyclerView", "android.widget.ScrollView");
        m.put("SwipeRefreshLayout", "android.widget.FrameLayout");
        m.put("ConstraintLayout", "android.widget.RelativeLayout");
        m.put("AppCompatButton", "android.widget.Button");
        m.put("AppCompatTextView", "android.widget.TextView");
        m.put("AppCompatEditText", "android.widget.EditText");
        m.put("AppCompatImageView", "android.widget.ImageView");
        m.put("SwitchCompat", "android.widget.Switch");
        m.put("RangeSlider", "android.widget.SeekBar");
        m.put("TabLayout", "android.widget.LinearLayout");
        m.put("BottomNavigationView", "android.widget.LinearLayout");
        m.put("MaterialToolbar", "android.widget.LinearLayout");
        m.put("CircularProgressIndicator", "android.widget.ProgressBar");
        m.put("LinearProgressIndicator", "android.widget.ProgressBar");
        return Collections.unmodifiableMap(m);
    }

    private static Map<String, String> initClassAliases() {
        Map<String, String> m = new HashMap<>();
        // Android core views outside android.widget
        m.put("View", "android.view.View");
        m.put("SurfaceView", "android.view.SurfaceView");
        m.put("TextureView", "android.view.TextureView");
        m.put("ViewStub", "android.view.ViewStub");
        m.put("WebView", "android.webkit.WebView");

        // AndroidX
        m.put("CardView", "androidx.cardview.widget.CardView");
        m.put("NestedScrollView", "androidx.core.widget.NestedScrollView");
        m.put("RecyclerView", "androidx.recyclerview.widget.RecyclerView");
        m.put("SwipeRefreshLayout", "androidx.swiperefreshlayout.widget.SwipeRefreshLayout");
        m.put("ConstraintLayout", "androidx.constraintlayout.widget.ConstraintLayout");
        m.put("AppCompatButton", "androidx.appcompat.widget.AppCompatButton");
        m.put("AppCompatTextView", "androidx.appcompat.widget.AppCompatTextView");
        m.put("AppCompatEditText", "androidx.appcompat.widget.AppCompatEditText");
        m.put("AppCompatImageView", "androidx.appcompat.widget.AppCompatImageView");
        m.put("SwitchCompat", "androidx.appcompat.widget.SwitchCompat");

        // Google Material Components
        m.put("MaterialButton", "com.google.android.material.button.MaterialButton");
        m.put("MaterialCardView", "com.google.android.material.card.MaterialCardView");
        m.put("MaterialTextView", "com.google.android.material.textview.MaterialTextView");
        m.put("TextInputLayout", "com.google.android.material.textfield.TextInputLayout");
        m.put("TextInputEditText", "com.google.android.material.textfield.TextInputEditText");
        m.put("MaterialCheckBox", "com.google.android.material.checkbox.MaterialCheckBox");
        m.put("MaterialRadioButton", "com.google.android.material.radiobutton.MaterialRadioButton");
        m.put("SwitchMaterial", "com.google.android.material.switchmaterial.SwitchMaterial");
        m.put("FloatingActionButton", "com.google.android.material.floatingactionbutton.FloatingActionButton");
        m.put("ExtendedFloatingActionButton", "com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton");
        m.put("Chip", "com.google.android.material.chip.Chip");
        m.put("ChipGroup", "com.google.android.material.chip.ChipGroup");
        m.put("Slider", "com.google.android.material.slider.Slider");
        m.put("RangeSlider", "com.google.android.material.slider.RangeSlider");
        m.put("TabLayout", "com.google.android.material.tabs.TabLayout");
        m.put("BottomNavigationView", "com.google.android.material.bottomnavigation.BottomNavigationView");
        m.put("CircularProgressIndicator", "com.google.android.material.progressindicator.CircularProgressIndicator");
        m.put("LinearProgressIndicator", "com.google.android.material.progressindicator.LinearProgressIndicator");
        m.put("MaterialToolbar", "com.google.android.material.appbar.MaterialToolbar");
        return Collections.unmodifiableMap(m);
    }

    public static void setImageLoader(ImageLoader il) {
        imageLoader = il;
    }

    public static class DynamicLayoutInfo {
        public final HashMap<String, Integer> nameToIdNumber = new HashMap<>();
        public final HashMap<String, View> idToView = new HashMap<>();
        public Object delegate;
        public EventListener eventListener;
        public GradientDrawable bgDrawable;
        public String requestedTag;
    }

    public static void setDelegate(View root, Object delegate) {
        if (root == null) return;
        getDynamicLayoutInfo(root).delegate = delegate;
    }

    public static void setEventListener(View root, EventListener listener) {
        if (root == null) return;
        getDynamicLayoutInfo(root).eventListener = listener;
    }

    public static View inflateName(Context context, String name) {
        return inflateName(context, name, null, null);
    }

    public static View inflateName(Context context, String name, ViewGroup parent) {
        return inflateName(context, name, parent, null);
    }

    public static View inflateName(Context context, String name, ViewGroup parent, EventListener listener) {
        if (name == null || name.trim().isEmpty()) {
            notifyError(listener, "XML source is empty.");
            return null;
        }
        String trimmed = name.trim();
        if (trimmed.startsWith("<")) {
            return inflate(context, trimmed, parent, listener);
        }

        // Direct filesystem path
        File directFile = new File(trimmed);
        if (directFile.exists() && directFile.isFile()) {
            try {
                return inflate(context, new FileInputStream(directFile), parent, listener);
            } catch (FileNotFoundException ignored) {
            }
        }

        // App-private file
        String fileName = trimmed.endsWith(".xml") ? trimmed : trimmed + ".xml";
        File savedFile = context.getFileStreamPath(fileName);
        if (savedFile != null && savedFile.exists()) {
            try {
                return inflate(context, new FileInputStream(savedFile), parent, listener);
            } catch (FileNotFoundException ignored) {
            }
        }

        // App Inventor / Android assets
        try {
            InputStream assetStream = context.getAssets().open(fileName);
            return inflate(context, assetStream, parent, listener);
        } catch (IOException ignored) {
        }

        // Compiled Android layout resource
        String resName = trimmed.endsWith(".xml") ? trimmed.substring(0, trimmed.length() - 4) : trimmed;
        int id = context.getResources().getIdentifier(resName, "layout", context.getPackageName());
        if (id > 0) {
            LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
            return inflater.inflate(id, parent, parent != null);
        }

        notifyError(listener, "Could not find XML layout: " + name);
        return null;
    }

    public static View inflate(Context context, File xmlPath) {
        try {
            return inflate(context, new FileInputStream(xmlPath), null, null);
        } catch (FileNotFoundException e) {
            Log.e(TAG, "File not found: " + xmlPath, e);
            return null;
        }
    }

    public static View inflate(Context context, String xml) {
        return inflate(context, xml, null, null);
    }

    public static View inflate(Context context, String xml, ViewGroup parent) {
        return inflate(context, xml, parent, null);
    }

    public static View inflate(Context context, String xml, ViewGroup parent, EventListener listener) {
        InputStream inputStream = new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
        return inflate(context, inputStream, parent, listener);
    }

    public static View inflate(Context context, InputStream inputStream) {
        return inflate(context, inputStream, null, null);
    }

    public static View inflate(Context context, InputStream inputStream, ViewGroup parent) {
        return inflate(context, inputStream, parent, null);
    }

    public static View inflate(Context context, InputStream inputStream, ViewGroup parent, EventListener listener) {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(true);
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document document = db.parse(inputStream);
            Context inflationContext = createMaterialSafeContext(context);
            View root = inflate(inflationContext, document.getDocumentElement(), parent, parent, listener);
            if (root != null && listener != null) {
                setEventListener(root, listener);
            }
            if (parent != null && listener != null) {
                setEventListener(parent, listener);
            }
            return root;
        } catch (Exception e) {
            Log.e(TAG, "Failed to inflate XML", e);
            notifyError(listener, "XML parse/inflate error: " + e.getMessage());
            return null;
        } finally {
            try {
                inputStream.close();
            } catch (IOException ignored) {
            }
        }
    }

    public static View inflate(Context context, Node node) {
        return inflate(context, node, null);
    }

    public static View inflate(Context context, Node node, ViewGroup parent) {
        return inflate(createMaterialSafeContext(context), node, parent, parent, null);
    }

    private static View inflate(Context context, Node node, ViewGroup parent, ViewGroup rootContainer,
            EventListener listener) {
        View mainView = getViewForName(context, node.getNodeName(), listener);
        if (mainView == null) {
            return null;
        }
        if (parent != null) {
            parent.addView(mainView);
        }
        Map<String, String> attrs = getAttributesMap(node);
        applyAttributes(mainView, attrs, parent, rootContainer != null ? rootContainer : (parent != null ? parent : mainView), listener);
        if (mainView instanceof ViewGroup && node.hasChildNodes()) {
            parseChildren(context, node, (ViewGroup) mainView,
                    rootContainer != null ? rootContainer : (ViewGroup) mainView, listener);
        }
        return mainView;
    }

    private static void parseChildren(Context context, Node node, ViewGroup mainView, ViewGroup rootContainer,
            EventListener listener) {
        NodeList nodeList = node.getChildNodes();
        for (int i = 0; i < nodeList.getLength(); i++) {
            Node currentNode = nodeList.item(i);
            if (currentNode.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            inflate(context, currentNode, mainView, rootContainer, listener);
        }
    }

    /**
     * Wraps the context with a MaterialComponents theme if available in the host app,
     * so Material Components can be inflated without crashing in App Inventor.
     */
    private static Context createMaterialSafeContext(Context base) {
        if (base == null) return null;
        Resources res = base.getResources();
        String pkg = base.getPackageName();
        String[] candidateThemes = {
                "Theme.MaterialComponents.Light.NoActionBar",
                "Theme.MaterialComponents.Light.DarkActionBar",
                "Theme.MaterialComponents.DayNight.NoActionBar",
                "Theme.MaterialComponents.Light",
                "Theme.MaterialComponents",
                "Theme_MaterialComponents_Light_NoActionBar",
                "Theme_MaterialComponents_Light"
        };
        for (String themeName : candidateThemes) {
            int themeId = res.getIdentifier(themeName, "style", pkg);
            if (themeId == 0) {
                themeId = res.getIdentifier(themeName.replace('.', '_'), "style", pkg);
            }
            if (themeId != 0) {
                ContextThemeWrapper wrapper = new ContextThemeWrapper(base, themeId);
                wrapper.getTheme().applyStyle(themeId, true);
                return wrapper;
            }
        }
        return base;
    }

    private static View getViewForName(Context context, String rawName, EventListener listener) {
        Class<?> directClazz = DIRECT_CLASSES.get(rawName);
        String name = resolveClassName(rawName);
        if (directClazz == null) {
            directClazz = DIRECT_CLASSES.get(name);
        }

        try {
            Class<?> clazz = directClazz != null ? directClazz : Class.forName(name);
            Constructor<?> constructor = clazz.getConstructor(Context.class);
            return (View) constructor.newInstance(context);
        } catch (Throwable t) {
            // If MaterialComponents theme/resources aren't present in the host (e.g. AI2 Companion),
            // gracefully fall back to the equivalent native Android widget so the layout still renders.
            String simple = rawName != null && rawName.contains(".")
                    ? rawName.substring(rawName.lastIndexOf('.') + 1)
                    : rawName;
            String fallbackName = FALLBACK_CLASSES.get(simple);
            if (fallbackName != null && !fallbackName.equals(name)) {
                try {
                    Class<?> fbClass = Class.forName(fallbackName);
                    Constructor<?> fbCtor = fbClass.getConstructor(Context.class);
                    Log.w(TAG, "Using fallback " + fallbackName + " for " + rawName + ": " + t.getMessage());
                    View fbView = (View) fbCtor.newInstance(context);
                    getDynamicLayoutInfo(fbView).requestedTag = simple;
                    return fbView;
                } catch (Throwable ignored) {
                }
            }
            Log.e(TAG, "Error instantiating view: " + name, t);
            Throwable cause = t.getCause() != null ? t.getCause() : t;
            notifyError(listener, "Failed to create view '" + rawName + "': " + cause.getMessage());
            return null;
        }
    }

    private static String resolveClassName(String name) {
        if (name == null) return "android.view.View";
        if (CLASS_ALIASES.containsKey(name)) {
            return CLASS_ALIASES.get(name);
        }
        if (!name.contains(".")) {
            return "android.widget." + name;
        }
        return name;
    }

    private static HashMap<String, String> getAttributesMap(Node currentNode) {
        NamedNodeMap attributeMap = currentNode.getAttributes();
        if (attributeMap == null) {
            return new HashMap<>();
        }
        int attributeCount = attributeMap.getLength();
        HashMap<String, String> attributes = new HashMap<>(attributeCount);
        for (int j = 0; j < attributeCount; j++) {
            Node attr = attributeMap.item(j);
            String nodeName = attr.getNodeName();
            if (nodeName.startsWith("xmlns:") || nodeName.equals("xmlns")) {
                continue;
            }
            if (nodeName.startsWith("android:")) {
                nodeName = nodeName.substring(8);
            } else if (nodeName.startsWith("app:")) {
                nodeName = nodeName.substring(4);
            } else if (nodeName.startsWith("tools:")) {
                continue;
            }
            attributes.put(nodeName, attr.getNodeValue());
        }
        return attributes;
    }

    @SuppressLint("NewApi")
    private static void applyAttributes(View view, Map<String, String> attrs, ViewGroup parent,
            View rootContainer, EventListener listener) {
        if (viewRunnables == null) {
            createViewRunnables();
        }
        ViewGroup.LayoutParams layoutParams = view.getLayoutParams();
        if (layoutParams == null) {
            layoutParams = new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }

        DisplayMetrics metrics = view.getResources().getDisplayMetrics();
        int marginLeft = 0, marginRight = 0, marginTop = 0, marginBottom = 0;
        int paddingLeft = view.getPaddingLeft();
        int paddingRight = view.getPaddingRight();
        int paddingTop = view.getPaddingTop();
        int paddingBottom = view.getPaddingBottom();
        boolean hasPaddingAttr = false;
        boolean hasCornerRadius = false;
        boolean hasCornerRadii = false;

        String viewId = null;
        if (attrs.containsKey("id")) {
            viewId = parseId(attrs.get("id"));
        }

        for (Map.Entry<String, String> entry : attrs.entrySet()) {
            String attr = entry.getKey();
            String val = entry.getValue();

            if (viewRunnables.containsKey(attr)) {
                try {
                    viewRunnables.get(attr).apply(view, val, parent, attrs);
                } catch (Throwable t) {
                    Log.w(TAG, "Failed applying attribute " + attr + "=" + val, t);
                }
                continue;
            }
            if (attr.startsWith("cornerRadius")) {
                hasCornerRadius = true;
                hasCornerRadii = !attr.equals("cornerRadius");
                continue;
            }

            int layoutRule = NO_LAYOUT_RULE;
            boolean layoutTarget = false;
            switch (attr) {
                case "id": {
                    String idValue = parseId(val);
                    int newId = highestIdNumberUsed++;
                    view.setId(newId);
                    DynamicLayoutInfo rootInfo = getDynamicLayoutInfo(rootContainer);
                    rootInfo.nameToIdNumber.put(idValue, newId);
                    rootInfo.idToView.put(idValue, view);
                    if (parent != null && parent != rootContainer) {
                        DynamicLayoutInfo parentInfo = getDynamicLayoutInfo(parent);
                        parentInfo.nameToIdNumber.put(idValue, newId);
                        parentInfo.idToView.put(idValue, view);
                    }
                    break;
                }
                case "width":
                case "layout_width":
                    layoutParams.width = parseSize(val, metrics, parent, true);
                    break;
                case "height":
                case "layout_height":
                    layoutParams.height = parseSize(val, metrics, parent, false);
                    break;
                case "layout_gravity":
                    if (layoutParams instanceof LinearLayout.LayoutParams) {
                        ((LinearLayout.LayoutParams) layoutParams).gravity = parseGravity(val);
                    } else if (layoutParams instanceof FrameLayout.LayoutParams) {
                        ((FrameLayout.LayoutParams) layoutParams).gravity = parseGravity(val);
                    }
                    break;
                case "layout_weight":
                    if (layoutParams instanceof LinearLayout.LayoutParams) {
                        ((LinearLayout.LayoutParams) layoutParams).weight = Float.parseFloat(val);
                    }
                    break;
                case "layout_below":
                    layoutRule = RelativeLayout.BELOW;
                    layoutTarget = true;
                    break;
                case "layout_above":
                    layoutRule = RelativeLayout.ABOVE;
                    layoutTarget = true;
                    break;
                case "layout_toLeftOf":
                case "layout_toStartOf":
                    layoutRule = RelativeLayout.LEFT_OF;
                    layoutTarget = true;
                    break;
                case "layout_toRightOf":
                case "layout_toEndOf":
                    layoutRule = RelativeLayout.RIGHT_OF;
                    layoutTarget = true;
                    break;
                case "layout_alignBottom":
                    layoutRule = RelativeLayout.ALIGN_BOTTOM;
                    layoutTarget = true;
                    break;
                case "layout_alignTop":
                    layoutRule = RelativeLayout.ALIGN_TOP;
                    layoutTarget = true;
                    break;
                case "layout_alignLeft":
                case "layout_alignStart":
                    layoutRule = RelativeLayout.ALIGN_LEFT;
                    layoutTarget = true;
                    break;
                case "layout_alignRight":
                case "layout_alignEnd":
                    layoutRule = RelativeLayout.ALIGN_RIGHT;
                    layoutTarget = true;
                    break;
                case "layout_alignParentBottom":
                    layoutRule = RelativeLayout.ALIGN_PARENT_BOTTOM;
                    break;
                case "layout_alignParentTop":
                    layoutRule = RelativeLayout.ALIGN_PARENT_TOP;
                    break;
                case "layout_alignParentLeft":
                case "layout_alignParentStart":
                    layoutRule = RelativeLayout.ALIGN_PARENT_LEFT;
                    break;
                case "layout_alignParentRight":
                case "layout_alignParentEnd":
                    layoutRule = RelativeLayout.ALIGN_PARENT_RIGHT;
                    break;
                case "layout_centerHorizontal":
                    layoutRule = RelativeLayout.CENTER_HORIZONTAL;
                    break;
                case "layout_centerVertical":
                    layoutRule = RelativeLayout.CENTER_VERTICAL;
                    break;
                case "layout_centerInParent":
                    layoutRule = RelativeLayout.CENTER_IN_PARENT;
                    break;
                case "layout_margin":
                    marginLeft = marginRight = marginTop = marginBottom =
                            DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    break;
                case "layout_marginHorizontal":
                    marginLeft = marginRight = DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, true);
                    break;
                case "layout_marginVertical":
                    marginTop = marginBottom = DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, false);
                    break;
                case "layout_marginLeft":
                case "layout_marginStart":
                    marginLeft = DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, true);
                    break;
                case "layout_marginTop":
                    marginTop = DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, false);
                    break;
                case "layout_marginRight":
                case "layout_marginEnd":
                    marginRight = DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, true);
                    break;
                case "layout_marginBottom":
                    marginBottom = DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, false);
                    break;
                case "padding":
                    paddingBottom = paddingLeft = paddingRight = paddingTop =
                            DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
                case "paddingHorizontal":
                    paddingLeft = paddingRight = DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
                case "paddingVertical":
                    paddingTop = paddingBottom = DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
                case "paddingLeft":
                case "paddingStart":
                    paddingLeft = DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
                case "paddingTop":
                    paddingTop = DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
                case "paddingRight":
                case "paddingEnd":
                    paddingRight = DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
                case "paddingBottom":
                    paddingBottom = DimensionConverter.stringToDimensionPixelSize(val, metrics);
                    hasPaddingAttr = true;
                    break;
            }
            if (layoutRule != NO_LAYOUT_RULE && layoutParams instanceof RelativeLayout.LayoutParams) {
                if (layoutTarget) {
                    int anchor = idNumFromIdString(rootContainer, parseId(val));
                    if (anchor == 0 && parent != null) {
                        anchor = idNumFromIdString(parent, parseId(val));
                    }
                    ((RelativeLayout.LayoutParams) layoutParams).addRule(layoutRule, anchor);
                } else if ("true".equalsIgnoreCase(val)) {
                    ((RelativeLayout.LayoutParams) layoutParams).addRule(layoutRule);
                }
            }
        }

        // Apply Material / CardView / Background styling
        applyMaterialAndBackground(view, attrs, metrics, hasCornerRadius, hasCornerRadii);
        applyMaterialVisualDefaults(view, attrs, metrics);

        if (layoutParams instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) layoutParams).setMargins(marginLeft, marginTop, marginRight, marginBottom);
        }
        if (hasPaddingAttr) {
            view.setPadding(paddingLeft, paddingTop, paddingRight, paddingBottom);
        }
        view.setLayoutParams(layoutParams);

        // Attach MIT App Inventor event listeners
        attachEventListeners(view, attrs, viewId, rootContainer, listener);
    }

    private static int parseSize(String val, DisplayMetrics metrics, ViewGroup parent, boolean horizontal) {
        if (val == null) return ViewGroup.LayoutParams.WRAP_CONTENT;
        switch (val) {
            case "wrap_content":
                return ViewGroup.LayoutParams.WRAP_CONTENT;
            case "fill_parent":
            case "match_parent":
                return ViewGroup.LayoutParams.MATCH_PARENT;
            default:
                return DimensionConverter.stringToDimensionPixelSize(val, metrics, parent, horizontal);
        }
    }

    private static void applyMaterialAndBackground(View view, Map<String, String> attrs, DisplayMetrics metrics,
            boolean hasCornerRadius, boolean hasCornerRadii) {
        String className = view.getClass().getName();
        boolean isCardView = className.contains("CardView");
        boolean isMaterialButton = className.endsWith("MaterialButton");

        if (isCardView) {
            applyCardViewAttributes(view, attrs, metrics);
            return;
        }

        if (view instanceof com.google.android.material.chip.Chip) {
            applyRealChipAttributes((com.google.android.material.chip.Chip) view, attrs, metrics);
            return;
        }

        if (view instanceof com.google.android.material.textfield.TextInputLayout) {
            applyRealTextInputLayoutAttributes((com.google.android.material.textfield.TextInputLayout) view, attrs, metrics);
            return;
        }

        if (view instanceof com.google.android.material.floatingactionbutton.FloatingActionButton) {
            applyRealFabAttributes((com.google.android.material.floatingactionbutton.FloatingActionButton) view, attrs);
            return;
        }

        // If CardView/MaterialCardView fell back to FrameLayout, still render card corner radius,
        // background color, border stroke, elevation, and contentPadding cleanly.
        if (view instanceof FrameLayout && (attrs.containsKey("cardCornerRadius")
                || attrs.containsKey("cardBackgroundColor") || attrs.containsKey("contentPadding"))) {
            GradientDrawable gd = new GradientDrawable();
            String bg = attrs.containsKey("cardBackgroundColor") ? attrs.get("cardBackgroundColor") : attrs.get("background");
            gd.setColor(bg != null ? parseColor(view, bg) : Color.WHITE);
            if (attrs.containsKey("cardCornerRadius")) {
                gd.setCornerRadius(DimensionConverter.stringToDimension(attrs.get("cardCornerRadius"), metrics));
            }
            if (attrs.containsKey("strokeColor")) {
                String sw = attrs.containsKey("strokeWidth") ? attrs.get("strokeWidth") : "1dp";
                gd.setStroke(DimensionConverter.stringToDimensionPixelSize(sw, metrics),
                        parseColor(view, attrs.get("strokeColor")));
            }
            view.setBackground(gd);
            if (attrs.containsKey("cardElevation") && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                view.setElevation(DimensionConverter.stringToDimension(attrs.get("cardElevation"), metrics));
            }
            if (attrs.containsKey("contentPadding")) {
                int cp = DimensionConverter.stringToDimensionPixelSize(attrs.get("contentPadding"), metrics);
                view.setPadding(cp, cp, cp, cp);
            }
            return;
        }

        if (isMaterialButton) {
            applyMaterialButtonAttributes(view, attrs, metrics);
        }

        if (attrs.containsKey("background") || attrs.containsKey("borderColor")) {
            String bgValue = attrs.get("background");
            if (bgValue != null && bgValue.startsWith("@drawable/")) {
                Drawable d = getDrawableByName(view, bgValue.substring("@drawable/".length()));
                if (d != null) view.setBackground(d);
            } else if (bgValue == null || bgValue.startsWith("#") || bgValue.startsWith("@color")) {
                boolean isBtn = view instanceof android.widget.Button;
                if ((isBtn && !isMaterialButton) || attrs.containsKey("pressedColor")) {
                    int bgColor = parseColor(view, bgValue == null ? "#00000000" : bgValue);
                    int pressedColor = attrs.containsKey("pressedColor")
                            ? parseColor(view, attrs.get("pressedColor"))
                            : adjustBrightness(bgColor, 0.9f);

                    GradientDrawable gd = buildShapeDrawable(view, attrs, metrics, bgColor, hasCornerRadius, hasCornerRadii);
                    GradientDrawable pressedGd = buildShapeDrawable(view, attrs, metrics, pressedColor, hasCornerRadius, hasCornerRadii);

                    StateListDrawable selector = new StateListDrawable();
                    selector.addState(new int[] { android.R.attr.state_pressed }, pressedGd);
                    selector.addState(new int[] {}, gd);
                    view.setBackground(selector);
                    getDynamicLayoutInfo(view).bgDrawable = gd;
                } else if (hasCornerRadius || attrs.containsKey("borderColor")) {
                    int bgColor = parseColor(view, bgValue == null ? "#00000000" : bgValue);
                    GradientDrawable gd = buildShapeDrawable(view, attrs, metrics, bgColor, hasCornerRadius, hasCornerRadii);
                    view.setBackground(gd);
                    getDynamicLayoutInfo(view).bgDrawable = gd;
                } else if (bgValue != null) {
                    if (isMaterialButton) {
                        try {
                            Method setBgTint = view.getClass().getMethod("setBackgroundTintList", ColorStateList.class);
                            setBgTint.invoke(view, ColorStateList.valueOf(parseColor(view, bgValue)));
                        } catch (Throwable ignored) {
                            view.setBackgroundColor(parseColor(view, bgValue));
                        }
                    } else {
                        view.setBackgroundColor(parseColor(view, bgValue));
                    }
                }
            }
        }
    }

    private static GradientDrawable buildShapeDrawable(View view, Map<String, String> attrs, DisplayMetrics metrics,
            int bgColor, boolean hasCornerRadius, boolean hasCornerRadii) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bgColor);
        if (hasCornerRadii) {
            float[] radii = new float[8];
            for (int i = 0; i < CORNERS.length; i++) {
                String key = "cornerRadius" + CORNERS[i];
                if (attrs.containsKey(key)) {
                    radii[i * 2] = radii[i * 2 + 1] = DimensionConverter.stringToDimension(attrs.get(key), metrics);
                }
            }
            gd.setCornerRadii(radii);
        } else if (hasCornerRadius) {
            gd.setCornerRadius(DimensionConverter.stringToDimension(attrs.get("cornerRadius"), metrics));
        }
        if (attrs.containsKey("borderColor")) {
            String borderWidth = attrs.containsKey("borderWidth") ? attrs.get("borderWidth") : "1dp";
            int borderWidthPx = DimensionConverter.stringToDimensionPixelSize(borderWidth, metrics);
            gd.setStroke(borderWidthPx, parseColor(view, attrs.get("borderColor")));
        }
        return gd;
    }

    private static void applyMaterialVisualDefaults(View view, Map<String, String> attrs, DisplayMetrics metrics) {
        String req = view.getTag() instanceof DynamicLayoutInfo
                ? ((DynamicLayoutInfo) view.getTag()).requestedTag
                : null;
        if (req == null) return;

        int materialPrimary = Color.parseColor("#6200EE");
        int chipBg = Color.parseColor("#E8DEF8");
        int chipStroke = Color.parseColor("#79747E");
        int chipText = Color.parseColor("#1D192B");

        switch (req) {
            case "Chip": {
                if (view instanceof TextView) {
                    TextView tv = (TextView) view;
                    tv.setAllCaps(false);
                    if (!attrs.containsKey("textColor")) {
                        tv.setTextColor(chipText);
                    }
                    tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    int hPad = DimensionConverter.stringToDimensionPixelSize("14dp", metrics);
                    int vPad = DimensionConverter.stringToDimensionPixelSize("6dp", metrics);
                    tv.setPadding(hPad, vPad, hPad, vPad);
                    tv.setMinHeight(DimensionConverter.stringToDimensionPixelSize("32dp", metrics));
                    tv.setMinimumHeight(DimensionConverter.stringToDimensionPixelSize("32dp", metrics));
                }
                if (!attrs.containsKey("background")) {
                    GradientDrawable gd = new GradientDrawable();
                    gd.setColor(attrs.containsKey("chipBackgroundColor")
                            ? parseColor(view, attrs.get("chipBackgroundColor"))
                            : chipBg);
                    float cRadius = attrs.containsKey("chipCornerRadius")
                            ? DimensionConverter.stringToDimension(attrs.get("chipCornerRadius"), metrics)
                            : DimensionConverter.stringToDimension("16dp", metrics);
                    gd.setCornerRadius(cRadius);
                    int cStroke = attrs.containsKey("chipStrokeColor")
                            ? parseColor(view, attrs.get("chipStrokeColor"))
                            : chipStroke;
                    String cStrokeW = attrs.containsKey("chipStrokeWidth") ? attrs.get("chipStrokeWidth") : "1dp";
                    gd.setStroke(DimensionConverter.stringToDimensionPixelSize(cStrokeW, metrics), cStroke);
                    view.setBackground(gd);
                }
                break;
            }
            case "MaterialButton":
            case "ExtendedFloatingActionButton": {
                if (view instanceof TextView) {
                    TextView tv = (TextView) view;
                    tv.setAllCaps(false);
                    if (!attrs.containsKey("textColor")) {
                        tv.setTextColor(Color.WHITE);
                    }
                }
                if (!attrs.containsKey("background")) {
                    int bg = attrs.containsKey("backgroundTint")
                            ? parseColor(view, attrs.get("backgroundTint"))
                            : materialPrimary;
                    float radius = attrs.containsKey("cornerRadius")
                            ? DimensionConverter.stringToDimension(attrs.get("cornerRadius"), metrics)
                            : DimensionConverter.stringToDimension(
                                    "ExtendedFloatingActionButton".equals(req) ? "24dp" : "8dp", metrics);
                    GradientDrawable gd = new GradientDrawable();
                    gd.setColor(bg);
                    gd.setCornerRadius(radius);
                    if (attrs.containsKey("strokeColor")) {
                        String sw = attrs.containsKey("strokeWidth") ? attrs.get("strokeWidth") : "1dp";
                        gd.setStroke(DimensionConverter.stringToDimensionPixelSize(sw, metrics),
                                parseColor(view, attrs.get("strokeColor")));
                    }
                    view.setBackground(gd);
                }
                break;
            }
            case "FloatingActionButton": {
                int size = DimensionConverter.stringToDimensionPixelSize("56dp", metrics);
                ViewGroup.LayoutParams lp = view.getLayoutParams();
                if (lp != null && lp.width == ViewGroup.LayoutParams.WRAP_CONTENT) {
                    lp.width = size;
                    lp.height = size;
                }
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(attrs.containsKey("backgroundTint")
                        ? parseColor(view, attrs.get("backgroundTint"))
                        : materialPrimary);
                view.setBackground(gd);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    view.setElevation(DimensionConverter.stringToDimension("6dp", metrics));
                }
                break;
            }
            case "TextInputLayout": {
                if (!attrs.containsKey("background")) {
                    GradientDrawable gd = new GradientDrawable();
                    gd.setColor(attrs.containsKey("boxBackgroundColor")
                            ? parseColor(view, attrs.get("boxBackgroundColor"))
                            : Color.WHITE);
                    gd.setCornerRadius(DimensionConverter.stringToDimension("8dp", metrics));
                    int boxStroke = attrs.containsKey("boxStrokeColor")
                            ? parseColor(view, attrs.get("boxStrokeColor"))
                            : Color.parseColor("#79747E");
                    gd.setStroke(DimensionConverter.stringToDimensionPixelSize("1dp", metrics), boxStroke);
                    view.setBackground(gd);
                    int p = DimensionConverter.stringToDimensionPixelSize("6dp", metrics);
                    view.setPadding(p, p, p, p);
                }
                break;
            }
            case "SwitchMaterial": {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && view instanceof android.widget.Switch) {
                    android.widget.Switch sw = (android.widget.Switch) view;
                    sw.setThumbTintList(ColorStateList.valueOf(materialPrimary));
                    sw.setTrackTintList(ColorStateList.valueOf(Color.parseColor("#B39DDB")));
                }
                break;
            }
            case "MaterialCheckBox":
            case "MaterialRadioButton": {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && view instanceof CompoundButton) {
                    ((CompoundButton) view).setButtonTintList(ColorStateList.valueOf(materialPrimary));
                }
                break;
            }
            case "Slider":
            case "RangeSlider": {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && view instanceof SeekBar) {
                    SeekBar sb = (SeekBar) view;
                    sb.setThumbTintList(ColorStateList.valueOf(materialPrimary));
                    sb.setProgressTintList(ColorStateList.valueOf(materialPrimary));
                }
                break;
            }
        }
    }

    private static void applyRealChipAttributes(com.google.android.material.chip.Chip chip,
            Map<String, String> attrs, DisplayMetrics metrics) {
        if (attrs.containsKey("chipBackgroundColor")) {
            chip.setChipBackgroundColor(ColorStateList.valueOf(parseColor(chip, attrs.get("chipBackgroundColor"))));
        }
        if (attrs.containsKey("chipCornerRadius")) {
            chip.setChipCornerRadius(DimensionConverter.stringToDimension(attrs.get("chipCornerRadius"), metrics));
        }
        if (attrs.containsKey("chipStrokeColor")) {
            chip.setChipStrokeColor(ColorStateList.valueOf(parseColor(chip, attrs.get("chipStrokeColor"))));
        }
        if (attrs.containsKey("chipStrokeWidth")) {
            chip.setChipStrokeWidth(DimensionConverter.stringToDimension(attrs.get("chipStrokeWidth"), metrics));
        }
        if (attrs.containsKey("checkable")) {
            chip.setCheckable("true".equalsIgnoreCase(attrs.get("checkable")));
        }
    }

    private static void applyRealTextInputLayoutAttributes(com.google.android.material.textfield.TextInputLayout til,
            Map<String, String> attrs, DisplayMetrics metrics) {
        if (attrs.containsKey("boxBackgroundMode")) {
            String mode = attrs.get("boxBackgroundMode").toLowerCase();
            if ("outline".equals(mode)) {
                til.setBoxBackgroundMode(com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_OUTLINE);
            } else if ("filled".equals(mode)) {
                til.setBoxBackgroundMode(com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_FILLED);
            } else if ("none".equals(mode)) {
                til.setBoxBackgroundMode(com.google.android.material.textfield.TextInputLayout.BOX_BACKGROUND_NONE);
            }
        }
        if (attrs.containsKey("boxBackgroundColor")) {
            til.setBoxBackgroundColor(parseColor(til, attrs.get("boxBackgroundColor")));
        }
        if (attrs.containsKey("boxStrokeColor")) {
            til.setBoxStrokeColor(parseColor(til, attrs.get("boxStrokeColor")));
        }
        if (attrs.containsKey("helperText")) {
            til.setHelperText(attrs.get("helperText"));
        }
        if (attrs.containsKey("error")) {
            til.setError(attrs.get("error"));
        }
    }

    private static void applyRealFabAttributes(com.google.android.material.floatingactionbutton.FloatingActionButton fab,
            Map<String, String> attrs) {
        if (attrs.containsKey("backgroundTint")) {
            fab.setBackgroundTintList(ColorStateList.valueOf(parseColor(fab, attrs.get("backgroundTint"))));
        }
    }

    private static void applyCardViewAttributes(View view, Map<String, String> attrs, DisplayMetrics metrics) {
        try {
            Class<?> cls = view.getClass();
            if (attrs.containsKey("cardCornerRadius")) {
                float radius = DimensionConverter.stringToDimension(attrs.get("cardCornerRadius"), metrics);
                cls.getMethod("setRadius", float.class).invoke(view, radius);
            }
            if (attrs.containsKey("cardElevation")) {
                float elev = DimensionConverter.stringToDimension(attrs.get("cardElevation"), metrics);
                cls.getMethod("setCardElevation", float.class).invoke(view, elev);
            }
            String bg = attrs.containsKey("cardBackgroundColor") ? attrs.get("cardBackgroundColor") : attrs.get("background");
            if (bg != null && (bg.startsWith("#") || bg.startsWith("@color"))) {
                cls.getMethod("setCardBackgroundColor", int.class).invoke(view, parseColor(view, bg));
            }
            if (attrs.containsKey("strokeColor")) {
                cls.getMethod("setStrokeColor", int.class).invoke(view, parseColor(view, attrs.get("strokeColor")));
            }
            if (attrs.containsKey("strokeWidth")) {
                int sw = DimensionConverter.stringToDimensionPixelSize(attrs.get("strokeWidth"), metrics);
                cls.getMethod("setStrokeWidth", int.class).invoke(view, sw);
            }
            if (attrs.containsKey("contentPadding")) {
                int cp = DimensionConverter.stringToDimensionPixelSize(attrs.get("contentPadding"), metrics);
                cls.getMethod("setContentPadding", int.class, int.class, int.class, int.class).invoke(view, cp, cp, cp, cp);
            }
        } catch (Throwable t) {
            Log.w(TAG, "CardView attribute error", t);
        }
    }

    private static void applyMaterialButtonAttributes(View view, Map<String, String> attrs, DisplayMetrics metrics) {
        try {
            Class<?> cls = view.getClass();
            if (attrs.containsKey("cornerRadius")) {
                int radius = DimensionConverter.stringToDimensionPixelSize(attrs.get("cornerRadius"), metrics);
                cls.getMethod("setCornerRadius", int.class).invoke(view, radius);
            }
            if (attrs.containsKey("strokeColor")) {
                cls.getMethod("setStrokeColor", ColorStateList.class)
                        .invoke(view, ColorStateList.valueOf(parseColor(view, attrs.get("strokeColor"))));
            }
            if (attrs.containsKey("strokeWidth")) {
                int sw = DimensionConverter.stringToDimensionPixelSize(attrs.get("strokeWidth"), metrics);
                cls.getMethod("setStrokeWidth", int.class).invoke(view, sw);
            }
            if (attrs.containsKey("backgroundTint")) {
                cls.getMethod("setBackgroundTintList", ColorStateList.class)
                        .invoke(view, ColorStateList.valueOf(parseColor(view, attrs.get("backgroundTint"))));
            }
        } catch (Throwable t) {
            Log.w(TAG, "MaterialButton attribute error", t);
        }
    }

    private static void attachEventListeners(final View view, Map<String, String> attrs, final String viewId,
            final View rootContainer, final EventListener directListener) {
        final String effectiveId = viewId != null ? viewId
                : (attrs.containsKey("onClick") ? attrs.get("onClick")
                : (attrs.containsKey("tag") ? attrs.get("tag") : null));

        boolean shouldAttachClick = effectiveId != null
                || "true".equalsIgnoreCase(attrs.get("clickable"))
                || view instanceof android.widget.Button
                || view.getClass().getName().endsWith("FloatingActionButton");

        if (shouldAttachClick) {
            final String clickId = effectiveId != null ? effectiveId : view.getClass().getSimpleName();
            view.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    EventListener l = resolveEventListener(directListener, rootContainer);
                    if (l != null) {
                        l.onViewClick(clickId, v);
                    }
                    if (attrs.containsKey("onClick")) {
                        invokeLegacyDelegateIfPresent(rootContainer, attrs.get("onClick"), v);
                    }
                }
            });

            view.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    EventListener l = resolveEventListener(directListener, rootContainer);
                    if (l != null) {
                        l.onViewLongClick(clickId, v);
                        return true;
                    }
                    return false;
                }
            });
        }

        if (effectiveId == null) {
            return;
        }

        if (view instanceof EditText) {
            ((EditText) view).addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    EventListener l = resolveEventListener(directListener, rootContainer);
                    if (l != null) {
                        l.onTextChanged(effectiveId, s != null ? s.toString() : "");
                    }
                }
            });
        }

        if (view instanceof CompoundButton) {
            ((CompoundButton) view).setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    EventListener l = resolveEventListener(directListener, rootContainer);
                    if (l != null) {
                        l.onCheckedChanged(effectiveId, isChecked);
                    }
                }
            });
        }

        if (view instanceof SeekBar) {
            ((SeekBar) view).setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    EventListener l = resolveEventListener(directListener, rootContainer);
                    if (l != null) {
                        l.onSeekBarChanged(effectiveId, progress, fromUser);
                    }
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {}

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        }

        // Material Slider listener via reflection so it works without crashing if Material isn't bundled
        if ("com.google.android.material.slider.Slider".equals(view.getClass().getName())) {
            attachMaterialSliderListener(view, effectiveId, rootContainer, directListener);
        }
    }

    private static void attachMaterialSliderListener(View slider, final String id,
            final View rootContainer, final EventListener directListener) {
        try {
            Class<?> listenerInterface = Class.forName("com.google.android.material.slider.Slider$OnChangeListener");
            Object proxy = Proxy.newProxyInstance(
                    listenerInterface.getClassLoader(),
                    new Class<?>[] { listenerInterface },
                    new InvocationHandler() {
                        @Override
                        public Object invoke(Object proxyObj, Method method, Object[] args) {
                            if ("onValueChange".equals(method.getName()) && args != null && args.length >= 3) {
                                float val = ((Number) args[1]).floatValue();
                                boolean fromUser = (Boolean) args[2];
                                EventListener l = resolveEventListener(directListener, rootContainer);
                                if (l != null) {
                                    l.onSliderChanged(id, val, fromUser);
                                }
                            }
                            return null;
                        }
                    });
            slider.getClass().getMethod("addOnChangeListener", listenerInterface).invoke(slider, proxy);
        } catch (Throwable t) {
            Log.w(TAG, "Unable to attach Material Slider listener", t);
        }
    }

    private static EventListener resolveEventListener(EventListener direct, View rootContainer) {
        if (direct != null) return direct;
        if (rootContainer != null && rootContainer.getTag() instanceof DynamicLayoutInfo) {
            return ((DynamicLayoutInfo) rootContainer.getTag()).eventListener;
        }
        return null;
    }

    private static void invokeLegacyDelegateIfPresent(View rootContainer, String methodName, View view) {
        if (rootContainer == null || !(rootContainer.getTag() instanceof DynamicLayoutInfo)) return;
        Object delegate = ((DynamicLayoutInfo) rootContainer.getTag()).delegate;
        if (delegate == null || methodName == null || methodName.isEmpty()) return;
        try {
            Method m = delegate.getClass().getMethod(methodName, View.class);
            m.invoke(delegate, view);
        } catch (NoSuchMethodException e) {
            try {
                Method m = delegate.getClass().getMethod(methodName);
                m.invoke(delegate);
            } catch (Throwable ignored) {
            }
        } catch (Throwable ignored) {
        }
    }

    private static void notifyError(EventListener listener, String message) {
        if (listener != null) {
            listener.onError(message);
        }
    }

    private static DynamicLayoutInfo getDynamicLayoutInfo(View target) {
        if (target.getTag() instanceof DynamicLayoutInfo) {
            return (DynamicLayoutInfo) target.getTag();
        }
        DynamicLayoutInfo info = new DynamicLayoutInfo();
        target.setTag(info);
        return info;
    }

    private static String parseId(String value) {
        if (value == null) return "";
        if (value.startsWith("@+id/")) {
            return value.substring(5);
        } else if (value.startsWith("@id/")) {
            return value.substring(4);
        }
        return value;
    }

    private static int parseGravity(String value) {
        int gravity = Gravity.NO_GRAVITY;
        if (value == null) return gravity;
        String[] parts = value.toLowerCase().split("[|]");
        for (String part : parts) {
            switch (part.trim()) {
                case "center":
                    gravity |= Gravity.CENTER;
                    break;
                case "left":
                case "start":
                case "textstart":
                    gravity |= Gravity.LEFT;
                    break;
                case "right":
                case "end":
                case "textend":
                    gravity |= Gravity.RIGHT;
                    break;
                case "top":
                    gravity |= Gravity.TOP;
                    break;
                case "bottom":
                    gravity |= Gravity.BOTTOM;
                    break;
                case "center_horizontal":
                    gravity |= Gravity.CENTER_HORIZONTAL;
                    break;
                case "center_vertical":
                    gravity |= Gravity.CENTER_VERTICAL;
                    break;
            }
        }
        return gravity;
    }

    public static int idNumFromIdString(View view, String id) {
        if (view == null || id == null) return 0;
        Object tag = view.getTag();
        if (tag instanceof DynamicLayoutInfo) {
            DynamicLayoutInfo info = (DynamicLayoutInfo) tag;
            if (info.nameToIdNumber.containsKey(id)) {
                return info.nameToIdNumber.get(id);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup grp = (ViewGroup) view;
            for (int i = 0; i < grp.getChildCount(); i++) {
                int val = idNumFromIdString(grp.getChildAt(i), id);
                if (val != 0) return val;
            }
        }
        return 0;
    }

    public static View findViewByIdString(View view, String id) {
        if (view == null || id == null) return null;
        String cleanId = parseId(id);
        Object tag = view.getTag();
        if (tag instanceof DynamicLayoutInfo) {
            View direct = ((DynamicLayoutInfo) tag).idToView.get(cleanId);
            if (direct != null) return direct;
        }
        int idNum = idNumFromIdString(view, cleanId);
        if (idNum == 0) return null;
        return view.findViewById(idNum);
    }

    public static int parseColor(View view, String text) {
        if (text == null || text.isEmpty()) return Color.TRANSPARENT;
        if (text.startsWith("@color/")) {
            Resources resources = view.getResources();
            int resId = resources.getIdentifier(text.substring("@color/".length()), "color",
                    view.getContext().getPackageName());
            if (resId != 0) {
                return resources.getColor(resId);
            }
            return Color.TRANSPARENT;
        }
        if (text.length() == 4 && text.startsWith("#")) {
            text = "#" + text.charAt(1) + text.charAt(1) + text.charAt(2) + text.charAt(2)
                    + text.charAt(3) + text.charAt(3);
        }
        return Color.parseColor(text);
    }

    public static int adjustBrightness(int color, float amount) {
        int alpha = Color.alpha(color);
        int red = Math.min(255, Math.max(0, (int) (Color.red(color) * amount)));
        int green = Math.min(255, Math.max(0, (int) (Color.green(color) * amount)));
        int blue = Math.min(255, Math.max(0, (int) (Color.blue(color) * amount)));
        return Color.argb(alpha, red, green, blue);
    }

    public static Drawable getDrawableByName(View view, String name) {
        Resources resources = view.getResources();
        int resId = resources.getIdentifier(name, "drawable", view.getContext().getPackageName());
        if (resId == 0) return null;
        return resources.getDrawable(resId);
    }

    public static void createViewRunnables() {
        viewRunnables = new HashMap<>(45);

        viewRunnables.put("scaleType", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof ImageView) {
                    ImageView.ScaleType scaleType = ImageView.ScaleType.FIT_CENTER;
                    switch (value.toLowerCase()) {
                        case "center":
                            scaleType = ImageView.ScaleType.CENTER;
                            break;
                        case "center_crop":
                        case "centercrop":
                            scaleType = ImageView.ScaleType.CENTER_CROP;
                            break;
                        case "center_inside":
                        case "centerinside":
                            scaleType = ImageView.ScaleType.CENTER_INSIDE;
                            break;
                        case "fit_center":
                        case "fitcenter":
                            scaleType = ImageView.ScaleType.FIT_CENTER;
                            break;
                        case "fit_end":
                        case "fitend":
                            scaleType = ImageView.ScaleType.FIT_END;
                            break;
                        case "fit_start":
                        case "fitstart":
                            scaleType = ImageView.ScaleType.FIT_START;
                            break;
                        case "fit_xy":
                        case "fitxy":
                            scaleType = ImageView.ScaleType.FIT_XY;
                            break;
                        case "matrix":
                            scaleType = ImageView.ScaleType.MATRIX;
                            break;
                    }
                    ((ImageView) view).setScaleType(scaleType);
                }
            }
        });

        viewRunnables.put("orientation", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof LinearLayout) {
                    ((LinearLayout) view).setOrientation(
                            "vertical".equalsIgnoreCase(value) ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
                }
            }
        });

        viewRunnables.put("weightSum", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof LinearLayout) {
                    ((LinearLayout) view).setWeightSum(Float.parseFloat(value));
                }
            }
        });

        viewRunnables.put("text", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setText(value);
                }
            }
        });

        viewRunnables.put("textSize", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setTextSize(TypedValue.COMPLEX_UNIT_PX,
                            DimensionConverter.stringToDimension(value, view.getResources().getDisplayMetrics()));
                }
            }
        });

        viewRunnables.put("textColor", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setTextColor(parseColor(view, value));
                }
            }
        });

        viewRunnables.put("textColorHint", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setHintTextColor(parseColor(view, value));
                }
            }
        });

        viewRunnables.put("textStyle", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    int typeFace = Typeface.NORMAL;
                    String lower = value.toLowerCase();
                    if (lower.contains("bold")) typeFace |= Typeface.BOLD;
                    if (lower.contains("italic")) typeFace |= Typeface.ITALIC;
                    ((TextView) view).setTypeface(((TextView) view).getTypeface(), typeFace);
                }
            }
        });

        viewRunnables.put("fontFamily", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    int style = ((TextView) view).getTypeface() != null ? ((TextView) view).getTypeface().getStyle() : Typeface.NORMAL;
                    ((TextView) view).setTypeface(Typeface.create(value, style));
                }
            }
        });

        viewRunnables.put("textAllCaps", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setAllCaps("true".equalsIgnoreCase(value));
                }
            }
        });

        viewRunnables.put("letterSpacing", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && view instanceof TextView) {
                    ((TextView) view).setLetterSpacing(Float.parseFloat(value));
                }
            }
        });

        viewRunnables.put("buttonTint", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && view instanceof CompoundButton) {
                    ((CompoundButton) view).setButtonTintList(ColorStateList.valueOf(parseColor(view, value)));
                }
            }
        });

        viewRunnables.put("progressTint", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && view instanceof ProgressBar) {
                    ((ProgressBar) view).setProgressTintList(ColorStateList.valueOf(parseColor(view, value)));
                }
            }
        });

        viewRunnables.put("tint", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && view instanceof ImageView) {
                    ((ImageView) view).setImageTintList(ColorStateList.valueOf(parseColor(view, value)));
                }
            }
        });

        viewRunnables.put("textAlignment", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                    int alignment = View.TEXT_ALIGNMENT_TEXT_START;
                    switch (value) {
                        case "center":
                            alignment = View.TEXT_ALIGNMENT_CENTER;
                            break;
                        case "right":
                        case "textEnd":
                            alignment = View.TEXT_ALIGNMENT_TEXT_END;
                            break;
                    }
                    view.setTextAlignment(alignment);
                } else if (view instanceof TextView) {
                    ((TextView) view).setGravity(parseGravity(value));
                }
            }
        });

        viewRunnables.put("ellipsize", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    TextUtils.TruncateAt where = TextUtils.TruncateAt.END;
                    switch (value) {
                        case "start":
                            where = TextUtils.TruncateAt.START;
                            break;
                        case "middle":
                            where = TextUtils.TruncateAt.MIDDLE;
                            break;
                        case "marquee":
                            where = TextUtils.TruncateAt.MARQUEE;
                            break;
                    }
                    ((TextView) view).setEllipsize(where);
                }
            }
        });

        viewRunnables.put("singleLine", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setSingleLine("true".equalsIgnoreCase(value));
                }
            }
        });

        viewRunnables.put("maxLines", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setMaxLines(Integer.parseInt(value));
                }
            }
        });

        viewRunnables.put("minLines", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setMinLines(Integer.parseInt(value));
                }
            }
        });

        viewRunnables.put("hint", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    ((TextView) view).setHint(value);
                } else if ("com.google.android.material.textfield.TextInputLayout".equals(view.getClass().getName())) {
                    try {
                        view.getClass().getMethod("setHint", CharSequence.class).invoke(view, value);
                    } catch (Throwable ignored) {}
                }
            }
        });

        viewRunnables.put("inputType", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof TextView) {
                    int inputType = 0;
                    switch (value) {
                        case "textEmailAddress":
                            inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS;
                            break;
                        case "textPassword":
                            inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD;
                            break;
                        case "number":
                            inputType = InputType.TYPE_CLASS_NUMBER;
                            break;
                        case "numberDecimal":
                            inputType = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL;
                            break;
                        case "phone":
                            inputType = InputType.TYPE_CLASS_PHONE;
                            break;
                        case "textMultiLine":
                            inputType = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE;
                            break;
                        case "text":
                            inputType = InputType.TYPE_CLASS_TEXT;
                            break;
                    }
                    if (inputType > 0) {
                        ((TextView) view).setInputType(inputType);
                    }
                }
            }
        });

        viewRunnables.put("gravity", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                int gravity = parseGravity(value);
                if (view instanceof TextView) {
                    ((TextView) view).setGravity(gravity);
                } else if (view instanceof LinearLayout) {
                    ((LinearLayout) view).setGravity(gravity);
                } else if (view instanceof RelativeLayout) {
                    ((RelativeLayout) view).setGravity(gravity);
                }
            }
        });

        viewRunnables.put("checked", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof CompoundButton) {
                    ((CompoundButton) view).setChecked("true".equalsIgnoreCase(value));
                }
            }
        });

        viewRunnables.put("max", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof ProgressBar) {
                    ((ProgressBar) view).setMax(Integer.parseInt(value));
                }
            }
        });

        viewRunnables.put("progress", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof ProgressBar) {
                    ((ProgressBar) view).setProgress(Integer.parseInt(value));
                }
            }
        });

        viewRunnables.put("indeterminate", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof ProgressBar) {
                    ((ProgressBar) view).setIndeterminate("true".equalsIgnoreCase(value));
                }
            }
        });

        viewRunnables.put("numStars", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof RatingBar) {
                    ((RatingBar) view).setNumStars(Integer.parseInt(value));
                }
            }
        });

        viewRunnables.put("rating", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof RatingBar) {
                    ((RatingBar) view).setRating(Float.parseFloat(value));
                }
            }
        });

        viewRunnables.put("valueFrom", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if ("com.google.android.material.slider.Slider".equals(view.getClass().getName())) {
                    try {
                        view.getClass().getMethod("setValueFrom", float.class).invoke(view, Float.parseFloat(value));
                    } catch (Throwable ignored) {}
                }
            }
        });

        viewRunnables.put("valueTo", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof SeekBar) {
                    ((SeekBar) view).setMax((int) Float.parseFloat(value));
                } else if ("com.google.android.material.slider.Slider".equals(view.getClass().getName())) {
                    try {
                        view.getClass().getMethod("setValueTo", float.class).invoke(view, Float.parseFloat(value));
                    } catch (Throwable ignored) {}
                }
            }
        });

        viewRunnables.put("value", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof SeekBar) {
                    ((SeekBar) view).setProgress((int) Float.parseFloat(value));
                } else if ("com.google.android.material.slider.Slider".equals(view.getClass().getName())) {
                    try {
                        view.getClass().getMethod("setValue", float.class).invoke(view, Float.parseFloat(value));
                    } catch (Throwable ignored) {}
                }
            }
        });

        viewRunnables.put("stepSize", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof RatingBar) {
                    ((RatingBar) view).setStepSize(Float.parseFloat(value));
                } else if ("com.google.android.material.slider.Slider".equals(view.getClass().getName())) {
                    try {
                        view.getClass().getMethod("setStepSize", float.class).invoke(view, Float.parseFloat(value));
                    } catch (Throwable ignored) {}
                }
            }
        });

        viewRunnables.put("src", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view instanceof ImageView) {
                    String imageName = value;
                    if (imageName.startsWith("//")) imageName = "http:" + imageName;
                    if (imageName.startsWith("http")) {
                        if (imageLoader != null) {
                            if (attrs.containsKey("cornerRadius")) {
                                int radius = DimensionConverter.stringToDimensionPixelSize(attrs.get("cornerRadius"),
                                        view.getResources().getDisplayMetrics());
                                imageLoader.loadRoundedImage((ImageView) view, imageName, radius);
                            } else {
                                imageLoader.loadImage((ImageView) view, imageName);
                            }
                        }
                    } else if (imageName.startsWith("@drawable/")) {
                        Drawable d = getDrawableByName(view, imageName.substring("@drawable/".length()));
                        if (d != null) ((ImageView) view).setImageDrawable(d);
                    } else {
                        // Try loading from App Inventor assets
                        try {
                            InputStream is = view.getContext().getAssets().open(imageName);
                            Drawable d = Drawable.createFromStream(is, null);
                            ((ImageView) view).setImageDrawable(d);
                            is.close();
                        } catch (IOException ignored) {
                        }
                    }
                }
            }
        });

        viewRunnables.put("visibility", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                int visibility = View.VISIBLE;
                String visValue = value.toLowerCase();
                if ("gone".equals(visValue)) {
                    visibility = View.GONE;
                } else if ("invisible".equals(visValue)) {
                    visibility = View.INVISIBLE;
                }
                view.setVisibility(visibility);
            }
        });

        viewRunnables.put("clickable", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                view.setClickable("true".equalsIgnoreCase(value));
            }
        });

        viewRunnables.put("enabled", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                view.setEnabled("true".equalsIgnoreCase(value));
            }
        });

        viewRunnables.put("alpha", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                view.setAlpha(Float.parseFloat(value));
            }
        });

        viewRunnables.put("elevation", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    view.setElevation(DimensionConverter.stringToDimension(value, view.getResources().getDisplayMetrics()));
                }
            }
        });

        viewRunnables.put("minWidth", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                view.setMinimumWidth(DimensionConverter.stringToDimensionPixelSize(value, view.getResources().getDisplayMetrics()));
            }
        });

        viewRunnables.put("minHeight", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                view.setMinimumHeight(DimensionConverter.stringToDimensionPixelSize(value, view.getResources().getDisplayMetrics()));
            }
        });

        viewRunnables.put("contentDescription", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                view.setContentDescription(value);
            }
        });

        viewRunnables.put("tag", new ViewParamRunnable() {
            @Override
            public void apply(View view, String value, ViewGroup parent, Map<String, String> attrs) {
                if (view.getTag() == null) {
                    view.setTag(value);
                }
            }
        });
    }
}
