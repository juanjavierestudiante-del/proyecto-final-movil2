package com.atajo.app.ui.tourism;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.data.images.RemoteImageLoader;
import com.atajo.app.data.tourism.TourismPhotoRepository;
import com.atajo.app.data.user.SessionManager;
import com.atajo.app.data.user.User;
import com.atajo.app.data.user.UserRepository;
import com.atajo.app.databinding.FragmentPlaceDetailBinding;
import com.atajo.app.models.Place;
import com.atajo.app.models.TourismPhoto;
import com.atajo.app.models.TourismPhotoType;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PlaceDetailFragment extends Fragment {

    private FragmentPlaceDetailBinding binding;
    private Place place;
    private TourismPhotoRepository photoRepository;
    private SessionManager sessionManager;
    private UserRepository userRepository;
    private GalleryAdapter galleryAdapter;

    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(
                    new ActivityResultContracts.PickMultipleVisualMedia(5),
                    uris -> {
                        if (uris != null && !uris.isEmpty()) {
                            showUploadDialog(new ArrayList<>(uris));
                        }
                    });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPlaceDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String placeId = getArguments() != null ? getArguments().getString("placeId") : null;
        place = placeId != null
                ? PlaceRepository.getInstance(requireContext()).findById(placeId)
                : null;

        if (place == null) {
            Toast.makeText(requireContext(), R.string.detail_not_found, Toast.LENGTH_SHORT).show();
            binding.getRoot().post(() -> {
                if (isAdded()) {
                    NavHostFragment.findNavController(this).navigateUp();
                }
            });
            return;
        }

        photoRepository = TourismPhotoRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());
        userRepository = UserRepository.getInstance(requireContext());

        binding.tvCategoryBadge.setText(
                PlaceCategories.label(requireContext(), place.getCategory())
                        .toUpperCase(Locale.getDefault()));
        binding.tvName.setText(place.getName());
        binding.tvZone.setText(place.getZone());
        binding.tvZoneValue.setText(place.getZone());
        binding.tvIdealValue.setText(place.getIdealFor());
        binding.tvShort.setText(place.getShortDescription());
        binding.tvDescription.setText(place.getDescription());

        binding.chipGroupHighlights.removeAllViews();
        for (String highlight : place.getHighlights()) {
            Chip chip = (Chip) getLayoutInflater()
                    .inflate(R.layout.chip_highlight, binding.chipGroupHighlights, false);
            chip.setText(highlight);
            binding.chipGroupHighlights.addView(chip);
        }

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.btnRoute.setOnClickListener(v -> openRouteFor(place));

        binding.rvGalleryPreview.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        galleryAdapter = new GalleryAdapter(GalleryAdapter.Mode.COMPACT,
                userId -> {
                    User user = userRepository.findById(userId);
                    return user != null ? user.getFullName() : "Usuario";
                },
                photo -> showViewer(photo));
        binding.rvGalleryPreview.setAdapter(galleryAdapter);
        binding.tvSeeGallery.setOnClickListener(v -> openGallery());
        binding.btnAddPhotos.setOnClickListener(v -> requestAddPhotos());

        getParentFragmentManager().setFragmentResultListener(
                PhotoUploadDialog.RESULT_KEY, this, (key, bundle) -> {
                    loadHero();
                    loadGallery();
                });

        loadHero();
        loadGallery();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            loadHero();
            loadGallery();
        }
    }

    /**
     * Portada real: oficial, luego comunidad; si no hay, placeholder con el
     * nombre. Nunca usa la antigua ilustracion local.
     */
    private void loadHero() {
        if (binding == null || place == null || photoRepository == null) {
            return;
        }
        showHeroPlaceholder();
        TourismPhoto cover = photoRepository.getCoverPhoto(place.getId());
        if (cover == null) {
            return;
        }
        RemoteImageLoader.getInstance(requireContext()).loadFull(cover, binding.ivHero,
                new RemoteImageLoader.Callback() {
                    @Override
                    public void onLoaded() {
                        if (binding == null) {
                            return;
                        }
                        binding.ivHero.setVisibility(View.VISIBLE);
                        binding.heroPlaceholder.setVisibility(View.GONE);
                        showHeroCredit(cover);
                    }

                    @Override
                    public void onError() {
                        if (binding == null) {
                            return;
                        }
                        showHeroPlaceholder();
                    }
                });
    }

    private void showHeroPlaceholder() {
        if (binding == null || place == null) {
            return;
        }
        binding.ivHero.setVisibility(View.GONE);
        binding.heroPlaceholder.setVisibility(View.VISIBLE);
        binding.tvHeroPlaceholderName.setText(place.getName());
        binding.tvHeroCredit.setVisibility(View.GONE);
    }

    private void showHeroCredit(TourismPhoto cover) {
        if (binding == null) {
            return;
        }
        if (cover.isOfficial()) {
            String author = cover.getAuthor().trim();
            String license = cover.getLicense().trim();
            if (!author.isEmpty() && !license.isEmpty()) {
                binding.tvHeroCredit.setText(getString(
                        R.string.detail_photo_credit_format, author, license));
                binding.tvHeroCredit.setVisibility(View.VISIBLE);
            } else {
                binding.tvHeroCredit.setVisibility(View.GONE);
            }
            return;
        }
        binding.tvHeroCredit.setText(R.string.detail_photo_community);
        binding.tvHeroCredit.setVisibility(View.VISIBLE);
    }

    private void loadGallery() {
        if (binding == null || place == null || galleryAdapter == null) {
            return;
        }
        List<TourismPhoto> photos = photoRepository.getByPlace(place.getId());
        boolean hasCommunity = false;
        for (TourismPhoto photo : photos) {
            if (photo.getType() == TourismPhotoType.COMUNIDAD) {
                hasCommunity = true;
                break;
            }
        }
        binding.tvGalleryEmpty.setVisibility(hasCommunity ? View.GONE : View.VISIBLE);

        int limit = Math.min(photos.size(), 6);
        galleryAdapter.setPhotos(photos.subList(0, limit));
    }

    private void requestAddPhotos() {
        if (!sessionManager.isLoggedIn()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.gallery_login_title)
                    .setMessage(R.string.gallery_login_message)
                    .setNegativeButton(R.string.action_cancel, null)
                    .setPositiveButton(R.string.gallery_login_action,
                            (dialog, which) -> NavHostFragment.findNavController(this)
                                    .navigate(R.id.loginFragment))
                    .show();
            return;
        }
        photoPicker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void showUploadDialog(List<Uri> uris) {
        String userId = sessionManager.getActiveUserId();
        if (userId == null) {
            return;
        }
        PhotoUploadDialog.newInstance(place.getId(), place.getName(), userId,
                        new ArrayList<>(uris))
                .show(getParentFragmentManager(), "photo_upload");
    }

    private void showViewer(TourismPhoto photo) {
        String contributor = "";
        if (!photo.isOfficial()) {
            User user = userRepository.findById(photo.getUserId());
            contributor = user != null ? user.getFullName() : "Usuario";
        }
        PhotoViewerDialog.newInstance(photo, place.getName(), contributor)
                .show(getParentFragmentManager(), "photo_viewer");
    }

    private void openGallery() {
        Bundle args = new Bundle();
        args.putString("placeId", place.getId());
        NavHostFragment.findNavController(this).navigate(R.id.placeGalleryFragment, args);
    }

    private void openRouteFor(Place place) {
        Bundle args = new Bundle();
        args.putString("destinationName", place.getName());
        args.putString("destinationId", place.getId());
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.homeFragment, false)
                .build();
        NavHostFragment.findNavController(this)
                .navigate(R.id.routeFragment, args, options);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        galleryAdapter = null;
    }
}
