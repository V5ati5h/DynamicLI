package dev.v5ati5h.dynamicli.utils;

import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.ViewGroup;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converts Android XML dimension strings (dp, dip, sp, px, pt, in, mm, and %)
 * into pixel values.
 */
public class DimensionConverter {
    private static final String TAG = "DimensionConverter";
    public static final Map<String, Float> cached = new HashMap<>();

    public static final Map<String, Integer> dimensionConstantLookup = initDimensionConstantLookup();

    private static Map<String, Integer> initDimensionConstantLookup() {
        Map<String, Integer> m = new HashMap<>();
        m.put("px", TypedValue.COMPLEX_UNIT_PX);
        m.put("dip", TypedValue.COMPLEX_UNIT_DIP);
        m.put("dp", TypedValue.COMPLEX_UNIT_DIP);
        m.put("sp", TypedValue.COMPLEX_UNIT_SP);
        m.put("pt", TypedValue.COMPLEX_UNIT_PT);
        m.put("in", TypedValue.COMPLEX_UNIT_IN);
        m.put("mm", TypedValue.COMPLEX_UNIT_MM);
        return Collections.unmodifiableMap(m);
    }

    private static final Pattern DIMENSION_PATTERN =
            Pattern.compile("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([a-zA-Z]+)\\s*$");

    public static int stringToDimensionPixelSize(String dimension, DisplayMetrics metrics, ViewGroup parent,
            boolean horizontal) {
        if (dimension != null && dimension.trim().endsWith("%") && parent != null) {
            String trimmed = dimension.trim();
            float pct = Float.parseFloat(trimmed.substring(0, trimmed.length() - 1)) / 100.0f;
            int parentSize = horizontal ? parent.getMeasuredWidth() : parent.getMeasuredHeight();
            if (parentSize <= 0) {
                parentSize = horizontal ? parent.getWidth() : parent.getHeight();
            }
            return (int) (pct * parentSize);
        }
        return stringToDimensionPixelSize(dimension, metrics);
    }

    public static int stringToDimensionPixelSize(String dimension, DisplayMetrics metrics) {
        final float f;
        if (cached.containsKey(dimension)) {
            f = cached.get(dimension);
        } else {
            InternalDimension internalDimension = stringToInternalDimension(dimension);
            f = TypedValue.applyDimension(internalDimension.unit, internalDimension.value, metrics);
            cached.put(dimension, f);
        }
        final int res = (int) (f >= 0 ? f + 0.5f : f - 0.5f);
        if (res != 0)
            return res;
        if (f == 0)
            return 0;
        if (f > 0)
            return 1;
        return -1;
    }

    public static float stringToDimension(String dimension, DisplayMetrics metrics) {
        if (cached.containsKey(dimension))
            return cached.get(dimension);
        InternalDimension internalDimension = stringToInternalDimension(dimension);
        float val = TypedValue.applyDimension(internalDimension.unit, internalDimension.value, metrics);
        cached.put(dimension, val);
        return val;
    }

    private static InternalDimension stringToInternalDimension(String dimension) {
        if (dimension == null) {
            throw new NumberFormatException("Null dimension");
        }
        Matcher matcher = DIMENSION_PATTERN.matcher(dimension);
        if (matcher.matches()) {
            float value = Float.parseFloat(matcher.group(1));
            String unit = matcher.group(2).toLowerCase();
            Integer dimensionUnit = dimensionConstantLookup.get(unit);
            if (dimensionUnit == null) {
                throw new NumberFormatException("Unknown dimension unit: " + unit);
            }
            return new InternalDimension(value, dimensionUnit);
        } else {
            Log.e(TAG, "Invalid dimension format: " + dimension);
            throw new NumberFormatException("Invalid dimension format: " + dimension);
        }
    }

    private static class InternalDimension {
        final float value;
        final int unit;

        InternalDimension(float value, int unit) {
            this.value = value;
            this.unit = unit;
        }
    }
}
