package com.atajo.app.ui.tourism;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;

import com.atajo.app.R;
import com.atajo.app.data.cloudinary.CloudinaryConfig;
import com.atajo.app.data.cloudinary.CloudinaryUploader;
import com.atajo.app.data.cloudinary.ImagePreparer;
import com.atajo.app.data.tourism.TourismPhotoRepository;
import com.atajo.app.databinding.DialogPhotoUploadBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Previsualización, confirmación y subida secuencial de las fotografías
 * seleccionadas. Solo se guardan las que Cloudinary acepta.
 */
public class PhotoUploadDialog extends DialogFragment {

    public static final String RESULT_KEY = "photo_upload_result";
    private static final String ARG_PLACE_ID = "placeId";
    private static final String ARG_PLACE_NAME = "placeName";
    private static final String ARG_USER_ID = "userId";
    private static final String ARG_URIS = "uris";

    private DialogPhotoUploadBinding binding;
    private final ExecutorService previewExecutor = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());

    private String placeId;
    private String placeName;
    private String userId;
    private ArrayList<Uri> uris;
    private CloudinaryUploader uploader;
    private TourismPhotoRepository repository;
    private int index;
    private int success;
    private int failed;
    private boolean uploading;
    private boolean finished;
    private String lastError = "";

    public static PhotoUploadDialog newInstance(String placeId, String placeName,
                                               String userId, ArrayList<Uri> uris) {
        PhotoUploadDialog dialog = new PhotoUploadDialog();
        Bundle args = new Bundle();
        args.putString(ARG_PLACE_ID, placeId);
        args.putString(ARG_PLACE_NAME, placeName);
        args.putString(ARG_USER_ID, userId);
        args.putParcelableArrayList(ARG_URIS, uris);
        dialog.setArguments(args);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogPhotoUploadBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = requireArguments();
        placeId = args.getString(ARG_PLACE_ID, "");
        placeName = args.getString(ARG_PLACE_NAME, "");
        userId = args.getString(ARG_USER_ID, "");
        uris = args.getParcelableArrayList(ARG_URIS);
        if (uris == null || uris.isEmpty()) {
            dismissAllowingStateLoss();
            return;
        }

        binding.tvSubtitle.setText(getString(R.string.gallery_upload_subtitle,
                uris.size(), placeName));
        binding.btnUpload.setText(getString(R.string.gallery_upload_confirm, uris.size()));
        binding.btnCancel.setOnClickListener(v -> {
            if (!uploading) {
                dismiss();
            }
        });
        binding.btnUpload.setOnClickListener(v -> {
            if (finished) {
                dismiss();
            } else {
                startUpload();
            }
        });

        addPreviews();
        setCancelable(true);
    }

    private void addPreviews() {
        if (binding == null) {
            return;
        }
        final android.content.Context appContext = requireContext().getApplicationContext();
        for (Uri uri : uris) {
            ImageView image = new ImageView(requireContext());
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    dp(64), dp(64));
            params.setMarginEnd(dp(6));
            image.setLayoutParams(params);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(ContextCompat.getColor(requireContext(),
                    R.color.navy_container));
            binding.containerPreviews.addView(image);
            previewExecutor.execute(() -> {
                Bitmap bitmap = ImagePreparer.decodePreview(appContext, uri, 240);
                if (bitmap != null) {
                    main.post(() -> {
                        if (isAdded() && binding != null) {
                            image.setImageBitmap(bitmap);
                        }
                    });
                }
            });
        }
    }

    private void startUpload() {
        if (binding == null || uploading || uris == null || uris.isEmpty()) {
            return;
        }
        CloudinaryConfig config = CloudinaryConfig.from(requireContext());
        if (!config.isConfigured()) {
            showError(getString(R.string.gallery_upload_not_configured));
            return;
        }
        if (userId == null || userId.isEmpty()) {
            showError(getString(R.string.gallery_login_title));
            return;
        }

        repository = TourismPhotoRepository.getInstance(requireContext());
        uploader = new CloudinaryUploader(requireContext(), config);
        uploading = true;
        finished = false;
        index = 0;
        success = 0;
        failed = 0;
        lastError = "";
        setCancelable(false);

        binding.tvError.setVisibility(View.GONE);
        binding.progress.setVisibility(View.VISIBLE);
        binding.progress.setMax(uris.size());
        binding.progress.setProgress(0);
        binding.tvProgress.setVisibility(View.VISIBLE);
        binding.btnCancel.setEnabled(false);
        binding.btnUpload.setEnabled(false);

        uploadNext();
    }

    private void uploadNext() {
        if (binding == null) {
            return;
        }
        if (index >= uris.size()) {
            finishUpload();
            return;
        }
        binding.tvProgress.setText(getString(R.string.gallery_upload_progress,
                index + 1, uris.size()));
        uploader.uploadAsync(placeId, userId, uris.get(index),
                new CloudinaryUploader.Callback() {
                    @Override
                    public void onSuccess(com.atajo.app.models.TourismPhoto photo) {
                        if (binding == null) {
                            return;
                        }
                        repository.add(photo);
                        success++;
                        index++;
                        binding.progress.setProgress(index);
                        uploadNext();
                    }

                    @Override
                    public void onError(CloudinaryUploader.CloudinaryException error) {
                        if (binding == null) {
                            return;
                        }
                        failed++;
                        lastError = error.getMessage();
                        index++;
                        binding.progress.setProgress(index);
                        uploadNext();
                    }
                });
    }

    private void finishUpload() {
        uploading = false;
        finished = true;
        setCancelable(true);
        if (binding == null) {
            return;
        }
        binding.progress.setProgress(uris.size());
        if (success == uris.size()) {
            binding.tvProgress.setText(getString(R.string.gallery_upload_done, success));
        } else {
            binding.tvProgress.setText(getString(R.string.gallery_upload_partial,
                    success, failed));
            if (!lastError.isEmpty()) {
                showError(lastError);
            }
        }
        binding.btnCancel.setVisibility(View.GONE);
        binding.btnUpload.setEnabled(true);
        binding.btnUpload.setText(R.string.gallery_upload_close);

        Bundle result = new Bundle();
        result.putString("placeId", placeId);
        result.putInt("success", success);
        result.putInt("failed", failed);
        getParentFragmentManager().setFragmentResult(RESULT_KEY, result);
    }

    private void showError(String message) {
        if (binding == null) {
            return;
        }
        binding.tvError.setText(message);
        binding.tvError.setVisibility(View.VISIBLE);
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.92f);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        previewExecutor.shutdownNow();
        if (uploader != null) {
            uploader.shutdown();
        }
    }
}
