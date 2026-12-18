# DynamicLI (Dynamic Layout Inflator)

<p align="center">
  <a href="https://github.com/V5ati5h/MakeViewUp/releases/latest"><img src="https://img.shields.io/github/v/release/V5ati5h/MakeViewUp?style=for-the-badge&color=blue" alt="Latest Release"/></a>
  <a href="https://github.com/V5ati5h/MakeViewUp/releases"><img src="https://img.shields.io/github/downloads/V5ati5h/MakeViewUp/total?style=for-the-badge&color=green" alt="Downloads"/></a>
  <img src="https://img.shields.io/badge/Android-5.0%2B%20(API%2021%2B)-brightgreen?style=for-the-badge" alt="Android 5.0+"/>
  <img src="https://img.shields.io/badge/Rush-v2-blueviolet?style=for-the-badge" alt="Rush v2"/>
  <img src="https://img.shields.io/badge/License-MIT-green?style=for-the-badge" alt="MIT License"/>
</p>

<p align="center">
  <a href="https://github.com/V5ati5h">GitHub</a> |
  <a href="https://www.youtube.com/@V5ati5h">YouTube</a>
</p>

An open-source **MIT App Inventor** extension that dynamically inflates **Native Android** and **Material Components** XML layouts inside MIT App Inventor **visible containers** (`HorizontalArrangement`, `VerticalArrangement`, `ScrollableArrangement`, etc.) at runtime, with full click, long-click, text, checkbox, SeekBar, and Material Slider event handling.

---

## ✨ Features

- **Native Android & Material Components Support**: Inflate standard Android widgets (`LinearLayout`, `RelativeLayout`, `FrameLayout`, `ScrollView`, `TextView`, `Button`, `EditText`, `ImageView`, `CheckBox`, `Switch`, `SeekBar`, `ProgressBar`, `RatingBar`, `WebView`, `View`, etc.) as well as AndroidX & Material Components (`CardView`, `MaterialCardView`, `MaterialButton`, `MaterialTextView`, `TextInputLayout`, `TextInputEditText`, `MaterialCheckBox`, `SwitchMaterial`, `FloatingActionButton`, `Chip`, `Slider`, etc.).
- **MIT App Inventor Visible Containers**: Inflates directly into any visible App Inventor container (`AndroidViewComponent` / `ViewGroup`) with safe validation.
- **Flexible XML Sources**: Load layouts from:
  - Raw XML strings (`<LinearLayout ...>...</LinearLayout>`)
  - App Inventor Asset files (`demo_layout.xml`)
  - Local file paths
  - Remote `http://` / `https://` URLs (fetched asynchronously)
- **Full Event Handling**:
  - `OnClick(id)` & `OnLongClick(id)` for any view with an `id`, `onClick`, or `clickable="true"`
  - `OnTextChanged(id, text)` for `EditText` / `TextInputEditText`
  - `OnCheckedChanged(id, isChecked)` for `CheckBox`, `Switch`, `SwitchMaterial`, `RadioButton`, `ToggleButton`
  - `OnSeekBarChanged(id, progress, fromUser)` for `SeekBar`
  - `OnSliderChanged(id, value, fromUser)` for Material `Slider`
  - `OnLayoutInflated(source)` & `OnError(error)`
- **Helper Blocks**: Easily read/update inflated views (`GetView`, `SetText`, `GetText`, `SetVisibility`, `SetEnabled`, `SetChecked`, `IsChecked`, `SetProgress`, `GetProgress`, `SetBackgroundColor`, `SetTextColor`, `SetImageFromAsset`, `ClearContainer`).

---

## 📥 Installation

1. Download `dev.v5ati5h.dynamicli.aix` from the [Latest Release](https://github.com/V5ati5h/DynamicLI/releases/latest).
2. Open your project in **MIT App Inventor 2** (or compatible builders).
3. Go to **Palette → Extension → Import extension** and upload `dev.v5ati5h.dynamicli.aix`.
4. Drag the **DynamicLI** non-visible component onto your Screen.
5. (Optional) Import the ready-to-run demo project from [`demo/DynamicLI_Demo.aia`](demo/DynamicLI_Demo.aia).

---

## 🚀 How to Use with MIT App Inventor & Native Android / Material Components

### 1. Target Visible Containers (MIT App Inventor)

`DynamicLI` only inflates into **MIT App Inventor visible container components** (`AndroidViewComponent` backed by a `ViewGroup`), such as:

- `VerticalArrangement`
- `HorizontalArrangement`
- `VerticalScrollArrangement`
- `HorizontalScrollArrangement`
- `TableArrangement`

> If you pass a non-container component (like a `Button` or `Label`), `DynamicLI` safely fires `OnError` instead of crashing.

### 2. Loading XML Layouts (`LoadXml`)

Pass any visible arrangement as `container` and your XML source as `xmlSource`:

- **Asset file**: `"demo_layout.xml"` (uploaded to App Inventor **Media / Assets**)
- **Raw XML string**: `"<LinearLayout ...>...</LinearLayout>"`
- **Local file path**: `"/storage/emulated/0/.../layout.xml"`
- **Remote URL**: `"https://example.com/layout.xml"` (fetched asynchronously and inflated on the UI thread)

When inflation finishes, **`OnLayoutInflated(source)`** is triggered.

### 3. Supported Native Android & Material Components

You can use **short tag names** or **full class names** in your XML:

- **Native Android Layouts & Views**:`LinearLayout`, `RelativeLayout`, `FrameLayout`, `ScrollView`, `HorizontalScrollView`, `TableLayout`, `TableRow`, `GridLayout`, `TextView`, `Button`, `ImageButton`, `EditText`, `ImageView`, `CheckBox`, `RadioButton`, `RadioGroup`, `Switch`, `ToggleButton`, `SeekBar`, `ProgressBar`, `RatingBar`, `Spinner`, `WebView`, `View`, `Space`
- **AndroidX & Material Components**:
  `CardView`, `MaterialCardView`, `MaterialButton`, `MaterialTextView`, `TextInputLayout`, `TextInputEditText`, `MaterialCheckBox`, `MaterialRadioButton`, `SwitchMaterial`, `FloatingActionButton`, `ExtendedFloatingActionButton`, `Chip`, `ChipGroup`, `Slider`, `NestedScrollView`, `RecyclerView`, `CircularProgressIndicator`, `LinearProgressIndicator`

> **Tip:** Both `android:` and `app:` attribute prefixes are supported (e.g., `app:cornerRadius="10dp"`, `app:cardCornerRadius="12dp"`, `app:cardElevation="4dp"`, `app:strokeColor="#1A73E8"`, `app:strokeWidth="1dp"`).

### 4. Handling Events & Updating Views in Blocks

1. Give any XML element an ID using `android:id="@+id/myButton"`.
2. When the user interacts with that view, `DynamicLI` automatically fires the matching App Inventor event with `id = "myButton"`:
   - **Tap / Long-press**: `OnClick(id)` / `OnLongClick(id)`
   - **Text input** (`EditText`, `TextInputEditText`): `OnTextChanged(id, text)`
   - **Toggles** (`CheckBox`, `Switch`, `SwitchMaterial`, `RadioButton`, `ToggleButton`): `OnCheckedChanged(id, isChecked)`
   - **SeekBar**: `OnSeekBarChanged(id, progress, fromUser)`
   - **Material Slider**: `OnSliderChanged(id, value, fromUser)`
3. Inside `OnClick(id)`, check `if id = "submitBtn"` and use `GetText("nameInput")`, `IsChecked("agreeCheck")`, `GetProgress("volumeSeek")`, `SetText("titleText", ...)`, `SetVisibility(...)`, `SetTextColor(...)`, or `SetBackgroundColor(...)`.

### 5. Using `RecyclerView` with Custom Item XML Layouts

`DynamicLI` includes a built-in `RecyclerView` adapter that inflates any custom XML layout per row/card:

1. Include `<RecyclerView android:id="@+id/demoRecycler" ... />` in your main XML layout (`demo/recycler_layout.xml`).
2. Create a custom item XML layout (`demo/recycler_item.xml`) with view IDs matching your JSON keys (e.g., `@+id/title`, `@+id/subtitle`, `@+id/actionBtn`).
3. When `OnLayoutInflated` fires, call **`SetRecyclerViewItems("demoRecycler", "recycler_item.xml", jsonItems, 1)`** (use `spanCount > 1` for a grid).
4. Handle row or child-button clicks via **`OnRecyclerItemClick(recyclerId, position, itemId, itemJson)`**.

### 6. Demo Project (`demo/DynamicLI_Demo.aia`)

Import [`demo/DynamicLI_Demo.aia`](demo/DynamicLI_Demo.aia) into MIT App Inventor to test everything out of the box:

- **Form Demo** (`demo_layout.xml`): Native Android + Material Components form with `GetText`, `IsChecked`, and `SetText`
- **All Views** (`all_components_layout.xml`): Showcases all supported Native Android & Material/AndroidX widgets in one scrollable view
- **RecyclerView** (`recycler_layout.xml` + `recycler_item.xml`): Custom `MaterialCardView` item rows populated from JSON with `OnRecyclerItemClick`
- Live event logging for `OnClick`, `OnTextChanged`, `OnCheckedChanged`, `OnSeekBarChanged`, `OnSliderChanged`, `OnRecyclerItemClick`, `OnLayoutInflated`, and `OnError`

---

## 🧩 Blocks Reference

### Methods

| Block                  | Parameters                                              | Returns | Description                                                                                               |
| ---------------------- | ------------------------------------------------------- | ------- | --------------------------------------------------------------------------------------------------------- |
| `LoadXml`            | `container` (Visible Component), `xmlSource` (Text) | –      | Loads XML from raw XML string, asset filename, file path, or HTTP/HTTPS URL into a visible container.     |
| `ClearContainer`     | `container` (Visible Component)                       | –      | Removes all inflated views from the target container.                                                     |
| `GetView`            | `id` (Text)                                           | Object  | Returns the inflated Android `View` matching the XML `id`.                                            |
| `SetText`            | `id` (Text), `text` (Text)                          | –      | Sets text on an inflated `TextView`, `Button`, `MaterialButton`, or `EditText`.                   |
| `GetText`            | `id` (Text)                                           | Text    | Gets current text from an inflated `TextView`, `Button`, or `EditText`.                             |
| `SetVisibility`      | `id` (Text), `visibility` (Text)                    | –      | Sets visibility (`"visible"`, `"invisible"`, or `"gone"`).                                          |
| `SetEnabled`         | `id` (Text), `enabled` (Boolean)                    | –      | Enables or disables an inflated view.                                                                     |
| `SetChecked`         | `id` (Text), `checked` (Boolean)                    | –      | Sets checked state on `CheckBox`, `Switch`, `SwitchMaterial`, `RadioButton`, or `ToggleButton`. |
| `IsChecked`          | `id` (Text)                                           | Boolean | Returns whether a compound button is checked.                                                             |
| `SetProgress`        | `id` (Text), `progress` (Number)                    | –      | Sets progress on a `ProgressBar` or `SeekBar`.                                                        |
| `GetProgress`        | `id` (Text)                                           | Number  | Gets progress from a `ProgressBar` or `SeekBar`.                                                      |
| `SetBackgroundColor` | `id` (Text), `color` (Color)                        | –      | Sets background color using an App Inventor color block.                                                  |
| `SetTextColor`       | `id` (Text), `color` (Color)                        | –      | Sets text color using an App Inventor color block.                                                        |
| `SetImageFromAsset`  | `id` (Text), `assetName` (Text)                     | –      | Loads an image from App Inventor assets into an `ImageView`.                                            |
| `SetRecyclerViewItems` | `recyclerViewId` (Text), `itemXmlSource` (Text), `jsonItems` (Text), `spanCount` (Number) | – | Populates an inflated `RecyclerView` with a custom item XML layout and JSON array (`spanCount <= 1` for list, `> 1` for grid). |
| `ClearRecyclerView` | `recyclerViewId` (Text) | – | Clears all items from an inflated `RecyclerView`. |

### Events

| Event                | Parameters                                                   | Description                                                                                  |
| -------------------- | ------------------------------------------------------------ | -------------------------------------------------------------------------------------------- |
| `OnLayoutInflated` | `source` (Text)                                            | Fired when the XML layout finishes inflating.                                                |
| `OnClick`          | `id` (Text)                                                | Fired when an inflated view is clicked.                                                      |
| `OnLongClick`      | `id` (Text)                                                | Fired when an inflated view is long-clicked.                                                 |
| `OnTextChanged`    | `id` (Text), `text` (Text)                               | Fired when text changes inside an `EditText` or `TextInputEditText`.                     |
| `OnCheckedChanged` | `id` (Text), `isChecked` (Boolean)                       | Fired when a `CheckBox`, `Switch`, `SwitchMaterial`, or `RadioButton` changes state. |
| `OnSeekBarChanged` | `id` (Text), `progress` (Number), `fromUser` (Boolean) | Fired when a `SeekBar` progress changes.                                                   |
| `OnSliderChanged`  | `id` (Text), `value` (Number), `fromUser` (Boolean)    | Fired when a Material `Slider` value changes.                                              |
| `OnRecyclerItemClick` | `recyclerId` (Text), `position` (Number), `itemId` (Text), `itemJson` (Text) | Fired when an item or bound child view inside an inflated `RecyclerView` is clicked. |
| `OnError`          | `error` (Text)                                             | Fired when an error occurs while loading, parsing, or inflating XML.                         |

---

## 📄 Example XML Layout

```xml
<LinearLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:id="@+id/titleText"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="DynamicLI Demo"
        android:textSize="20sp"
        android:textStyle="bold"
        android:textColor="#1A1C1E"
        android:layout_marginBottom="12dp" />

    <EditText
        android:id="@+id/nameInput"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="Enter your name"
        android:padding="12dp"
        android:background="#F1F3F4"
        app:cornerRadius="8dp"
        android:layout_marginBottom="12dp" />

    <CheckBox
        android:id="@+id/agreeCheck"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Enable notifications"
        android:checked="true"
        android:layout_marginBottom="12dp" />

    <Button
        android:id="@+id/submitBtn"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Submit"
        android:textColor="#FFFFFF"
        android:background="#1A73E8"
        app:cornerRadius="10dp"
        android:padding="12dp" />
</LinearLayout>
```

---

## 🛠️ Building from Source

This project uses [Rush](https://github.com/ShreyashSaitwal/rush-cli) 2.x.

```sh
# Standard build
rush build

# Optimized & obfuscated release build
rush build --optimize
```

The compiled extension will be generated at `out/dev.v5ati5h.dynamicli.aix`.

---

## 🤝 Contributing

This repository is public and contributions are welcome! Feel free to open issues or submit pull requests against the `main` branch.

---

## 💖 Support the Developer

If this extension helps you build better apps, consider supporting development:

<p align="center">
  <a href="https://buymeacoffee.com/v5ati5h"><img src="https://img.shields.io/badge/Buy%20Me%20a%20Coffee-v5ati5h-FFDD00?style=for-the-badge&logo=buy-me-a-coffee&logoColor=black" alt="Buy Me a Coffee"/></a>
  <a href="https://paypal.me/v5ati5h"><img src="https://img.shields.io/badge/PayPal-v5ati5h-00457C?style=for-the-badge&logo=paypal&logoColor=white" alt="PayPal"/></a>
</p>

- ☕ **Buy Me a Coffee**: [https://buymeacoffee.com/v5ati5h](https://buymeacoffee.com/v5ati5h)
- 💙 **PayPal**: [https://paypal.me/v5ati5h](https://paypal.me/v5ati5h)

---

## 📄 License

Licensed under the [MIT License](LICENSE).
Created by [Satish Vishwakarma](https://github.com/V5ati5h).
