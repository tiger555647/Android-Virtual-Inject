package com.reveny.virtualinject.ui.fragment;

import android.app.Activity;
import android.app.Dialog;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.text.HtmlCompat;
import androidx.fragment.app.DialogFragment;

import com.reveny.virtualinject.BuildConfig;
import com.reveny.virtualinject.R;
import com.reveny.virtualinject.databinding.DialogAboutBinding;
import com.reveny.virtualinject.databinding.FragmentHomeBinding;
import com.reveny.virtualinject.ui.dialog.BlurBehindDialogBuilder;
import com.reveny.virtualinject.util.Utility;
import com.reveny.virtualinject.util.chrome.LinkTransformationMethod;
import com.vcore.BlackBoxCore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

import rikka.material.app.LocaleDelegate;

public class HomeFragment extends BaseFragment {
    private static final String TAG = "VirtualInjectLog";

    private String selectedApp;
    private String libraryPath;

    private FragmentHomeBinding binding;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void onPrepareOptionsMenu(Menu menu) {
        menu.findItem(R.id.about).setOnMenuItemClickListener(item -> {
            showAbout();
            return true;
        });
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != 1 || resultCode != Activity.RESULT_OK) {
            return;
        }

        if (data == null || data.getData() == null) {
            Toast.makeText(getActivity(), "File selection failed", Toast.LENGTH_SHORT).show();
            return;
        }

        Uri fileUri = data.getData();

        String fileName = null;
        try (android.database.Cursor cursor = requireContext().getContentResolver().query(fileUri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (column >= 0) fileName = cursor.getString(column);
            }
        }
        if (fileName == null) fileName = fileUri.getLastPathSegment();

        if (fileName != null && fileName.toLowerCase().endsWith(".so")) {
            libraryPath = fileName;
            Toast.makeText(getActivity(), "File Selected: " + libraryPath, Toast.LENGTH_LONG).show();

            // Define destination file in cache directory
            File dest = new File(requireContext().getCacheDir(), "libinject.so");

            try (InputStream inputStream = requireContext().getContentResolver().openInputStream(fileUri);
                 OutputStream outputStream = new FileOutputStream(dest)) {

                // Copy the file content from InputStream to OutputStream
                byte[] buffer = new byte[1024];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }

                Log.i(TAG, "Copied library file to: " + dest.getAbsolutePath());
                binding.libPath.setText(libraryPath);

            } catch (IOException e) {
                Log.e(TAG, "Failed to copy library file", e);
                Toast.makeText(getActivity(), "Failed to copy library file", Toast.LENGTH_SHORT).show();
                e.printStackTrace();
            }
        } else {
            Toast.makeText(getActivity(), "Invalid file type selected. Please select a .so or .dex file.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        setupToolbar(binding.toolbar, null, R.string.app_name, R.menu.menu_home);
        binding.toolbar.setNavigationIcon(null);
        binding.toolbar.setOnClickListener(null);
        binding.appBar.setLiftable(true);
        binding.nestedScrollView.getBorderViewDelegate().setBorderVisibilityChangedListener((top, oldTop, bottom, oldBottom) -> binding.appBar.setLifted(!top));
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);

        setupApplist();

        binding.libPathChoose.setEndIconOnClickListener(v -> {
            Intent chooseFile = new Intent(Intent.ACTION_GET_CONTENT);
            chooseFile.setType("*/*");

            // For .so
            chooseFile.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/octet-stream"});
            chooseFile = Intent.createChooser(chooseFile, "Choose a .so file");
            startActivityForResult(chooseFile, 1);
        });

        binding.installButton.setOnClickListener(v -> {
            if (selectedApp != null) {
                Log.i(TAG, "Installing: " + selectedApp);
                BlackBoxCore.get().installPackageAsUser(selectedApp, 0);

                boolean isInstalled = BlackBoxCore.get().isInstalled(selectedApp, 0);
                Log.i(TAG, "isInstalled: " + isInstalled);
                if (!isInstalled) {
                    Toast.makeText(requireContext(), "Failed to install", Toast.LENGTH_SHORT).show();
                }

                Toast.makeText(requireContext(), "Installed", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Please select an app", Toast.LENGTH_SHORT).show();
            }
        });

        binding.launchButton.setOnClickListener(v -> {
            if (selectedApp != null && libraryPath != null) {
                boolean isInstalled = BlackBoxCore.get().isInstalled(selectedApp, 0);
                if (!isInstalled) {
                    Toast.makeText(requireContext(), "Please install the app first", Toast.LENGTH_SHORT).show();
                    return;
                }
                Log.i(TAG, "Launching: " + selectedApp);
                BlackBoxCore.get().launchApk(selectedApp, 0);
            } else {
                Toast.makeText(requireContext(), "Please select a valid app and library path", Toast.LENGTH_SHORT).show();
            }
        });

        return binding.getRoot();
    }

    private void setupApplist() {
        List<String> installedApps = Utility.getInstalledApps(requireContext());
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            installedApps
        );
        binding.appSelectorText.setAdapter(adapter);

        binding.appSelectorText.setOnItemClickListener((parent, view, position, id) -> {
            String selected = (String) parent.getItemAtPosition(position);
            selectedApp = selected;
            Log.i(TAG, "Selected: " + selected);
        });
        binding.appSelectorText.setOnFocusChangeListener((view, hasFocus) -> {
            if (hasFocus) return;

            String currText = binding.appSelectorText.getText().toString();
            if (installedApps.stream().noneMatch(c -> c.equals(currText))) {
                binding.appSelectorText.setText("");
                selectedApp = null;
            }
        });
    }

    public static class AboutDialog extends DialogFragment {
        @NonNull
        @Override
        public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
            DialogAboutBinding binding = DialogAboutBinding.inflate(getLayoutInflater(), null, false);
            setupAboutDialog(binding);
            return new BlurBehindDialogBuilder(requireContext()).setView(binding.getRoot()).create();
        }

        private void setupAboutDialog(DialogAboutBinding binding) {
            binding.designAboutTitle.setText(R.string.app_name);
            binding.designAboutInfo.setMovementMethod(LinkMovementMethod.getInstance());
            binding.designAboutInfo.setTransformationMethod(new LinkTransformationMethod(requireActivity()));
            binding.designAboutInfo.setText(HtmlCompat.fromHtml(getString(
                    R.string.about_view_source_code,
                    "<b><a href=\"https://t.me/revenyy\">Telegram</a></b>",
                    "<b><a href=\"https://github.com/reveny/\">Reveny</a></b>"), HtmlCompat.FROM_HTML_MODE_LEGACY));
            binding.designAboutVersion.setText(String.format(LocaleDelegate.getDefaultLocale(), "%s (%d)", BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));
        }
    }


    private void showAbout() {
        // Showing the About Dialog
        new AboutDialog().show(getChildFragmentManager(), "about");
    }


    @Override
    public void onResume() {
        super.onResume();
        if (android.os.Build.VERSION.SDK_INT < 30) return;
        android.app.ActivityManager am = (android.app.ActivityManager) requireContext().getSystemService(android.content.Context.ACTIVITY_SERVICE);
        StringBuilder report = new StringBuilder("Android " + android.os.Build.VERSION.RELEASE + ", " + android.os.Build.MODEL + "\n\n");
        for (android.app.ApplicationExitInfo info : am.getHistoricalProcessExitReasons(null, 0, 8)) {
            report.append(new java.util.Date(info.getTimestamp())).append("\n")
                  .append(info.getProcessName())
                  .append("\nreason=").append(info.getReason())
                  .append(" status=").append(info.getStatus()).append("\n")
                  .append(info.getDescription()).append("\n\n");
        }
        try {
            java.io.File saved = new java.io.File(requireContext().getFilesDir(), "last_crash.txt");
            report.insert(0, new String(java.nio.file.Files.readAllBytes(saved.toPath())) + "\n\n");
        } catch (Exception ignored) { }
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("Crash report")
                .setMessage(report)
                .setPositiveButton("OK", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
