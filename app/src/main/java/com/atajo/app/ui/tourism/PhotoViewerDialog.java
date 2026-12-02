package com.atajo.app.ui.tourism;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.atajo.app.R;
import com.atajo.app.data.images.RemoteImageLoader;
import com.atajo.app.databinding.DialogPhotoViewerBinding;
import com.atajo.app.models.TourismPhoto;
import com.atajo.app.models.TourismPhotoType;

public class PhotoViewerDialog extends DialogFragment {

    private static final String ARG_ID = "id";
    private static final String ARG_PLACE_ID = "placeId";
    private static final String ARG_USER_ID = "userId";
    private static final String ARG_URL = "url";
    private static final String ARG_PUBLIC_ID = "publicId";
    private static final String ARG_CREATED_AT = "createdAt";
    private static final String ARG_TYPE = "type";
    private static final String ARG_AUTHOR = "author";
    private static final String ARG_LICENSE = "license";
    private static final String ARG_SOURCE_URL = "sourceUrl";
    private static final String ARG_PLACE_NAME = "placeName";
    private static final String ARG_CONTRIBUTOR = "contributor";

    private DialogPhotoViewerBinding binding;

    public static PhotoViewerDialog newInstance(TourismPhoto photo, String placeName,
                                                String contributorName) {
        PhotoViewerDialog dialog = new PhotoViewerDialog();
        Bundle args = new Bundle();
        args.putString(ARG_ID, photo.getId());
        args.putString(ARG_PLACE_ID, photo.getPlaceId());
        args.putString(ARG_USER_ID, photo.getUserId());
        args.putString(ARG_URL, photo.getUrl());
        args.putString(ARG_PUBLIC_ID, photo.getPublicId());
        args.putLong(ARG_CREATED_AT, photo.getCreatedAt());
        args.putString(ARG_TYPE, photo.getType().name());
        args.putString(ARG_AUTHOR, photo.getAuthor());
        args.putString(ARG_LICENSE, photo.getLicense());
        args.putString(ARG_SOURCE_URL, photo.getSourceUrl());
        args.putString(ARG_PLACE_NAME, placeName);
        args.putString(ARG_CONTRIBUTOR, contributorName);
        dialog.setArguments(args);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogPhotoViewerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Bundle args = requireArguments();
        TourismPhoto photo = photoFrom(args);
        String placeName = args.getString(ARG_PLACE_NAME, "");
        String contributor = args.getString(ARG_CONTRIBUTOR, "");

        binding.btnClose.setOnClickListener(v -> dismiss());
        binding.tvPlace.setText(placeName);

        if (photo.isOfficial()) {
            binding.tvBadge.setText(R.string.gallery_official);
            binding.tvBadge.setBackgroundResource(R.drawable.bg_badge_official);
            binding.tvBadge.setTextColor(requireContext().getColor(R.color.brand_teal_dark));

            String author = photo.getAuthor().trim();
            String license = photo.getLicense().trim();
            String meta = author;
            if (!license.isEmpty()) {
                meta = meta.isEmpty() ? license : meta + " · " + license;
            }
            binding.tvMeta.setText(meta.isEmpty() ? "Atajo" : meta);

            if (!photo.getSourceUrl().isEmpty()) {
                binding.tvSource.setVisibility(View.VISIBLE);
                binding.tvSource.setOnClickListener(v -> openSource(photo.getSourceUrl()));
            } else {
                binding.tvSource.setVisibility(View.GONE);
            }
        } else {
            binding.tvBadge.setText(R.string.gallery_community);
            binding.tvBadge.setBackgroundResource(R.drawable.bg_badge_community);
            binding.tvBadge.setTextColor(requireContext().getColor(R.color.brand_coral_dark));

            String by = getString(R.string.gallery_photo_by,
                    contributor != null && !contributor.isEmpty() ? contributor : "Usuario");
            String date = PhotoDateFormatter.format(photo.getCreatedAt());
            binding.tvMeta.setText(date.isEmpty() ? by
                    : by + " · " + getString(R.string.gallery_photo_date, date));
            binding.tvSource.setVisibility(View.GONE);
        }

        binding.progress.setVisibility(View.VISIBLE);
        RemoteImageLoader.getInstance(requireContext()).loadFull(photo, binding.ivPhoto,
                new RemoteImageLoader.Callback() {
                    @Override
                    public void onLoaded() {
                        if (binding != null) {
                            binding.progress.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onError() {
                        if (binding != null) {
                            binding.progress.setVisibility(View.GONE);
                            binding.tvError.setVisibility(View.VISIBLE);
                        }
                    }
                });
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
    }

    private TourismPhoto photoFrom(Bundle args) {
        TourismPhotoType type;
        try {
            type = TourismPhotoType.valueOf(args.getString(ARG_TYPE,
                    TourismPhotoType.COMUNIDAD.name()));
        } catch (IllegalArgumentException e) {
            type = TourismPhotoType.COMUNIDAD;
        }
        return new TourismPhoto(
                args.getString(ARG_ID, ""),
                args.getString(ARG_PLACE_ID, ""),
                args.getString(ARG_USER_ID, ""),
                args.getString(ARG_URL),
                args.getString(ARG_PUBLIC_ID),
                args.getLong(ARG_CREATED_AT, 0L),
                type,
                args.getString(ARG_AUTHOR, ""),
                args.getString(ARG_LICENSE, ""),
                args.getString(ARG_SOURCE_URL, "")
        );
    }

    private void openSource(String sourceUrl) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(sourceUrl)));
        } catch (ActivityNotFoundException ignored) {
            // Sin navegador disponible.
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
