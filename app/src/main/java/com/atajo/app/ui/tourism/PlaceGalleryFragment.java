package com.atajo.app.ui.tourism;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.GridLayoutManager;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.data.tourism.TourismPhotoRepository;
import com.atajo.app.data.user.SessionManager;
import com.atajo.app.data.user.User;
import com.atajo.app.data.user.UserRepository;
import com.atajo.app.databinding.FragmentPlaceGalleryBinding;
import com.atajo.app.models.Place;
import com.atajo.app.models.TourismPhoto;
import com.atajo.app.models.TourismPhotoType;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class PlaceGalleryFragment extends Fragment {

    private FragmentPlaceGalleryBinding binding;
    private Place place;
    private TourismPhotoRepository photoRepository;
    private SessionManager sessionManager;
    private UserRepository userRepository;
    private GalleryAdapter adapter;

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
        binding = FragmentPlaceGalleryBinding.inflate(inflater, container, false);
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
            NavHostFragment.findNavController(this).navigateUp();
            return;
        }

        photoRepository = TourismPhotoRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());
        userRepository = UserRepository.getInstance(requireContext());

        binding.tvPlaceName.setText(place.getName());
        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.btnAddPhotos.setOnClickListener(v -> requestAddPhotos());

        adapter = new GalleryAdapter(GalleryAdapter.Mode.GRID,
                userId -> {
                    User user = userRepository.findById(userId);
                    return user != null ? user.getFullName() : "Usuario";
                },
                photo -> showViewer(photo));

        binding.rvGallery.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvGallery.setAdapter(adapter);

        getParentFragmentManager().setFragmentResultListener(
                PhotoUploadDialog.RESULT_KEY, this, (key, bundle) -> loadPhotos());

        loadPhotos();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            loadPhotos();
        }
    }

    private void loadPhotos() {
        if (binding == null || place == null) {
            return;
        }
        List<TourismPhoto> photos = photoRepository.getByPlace(place.getId());
        adapter.setPhotos(photos);

        boolean hasCommunity = false;
        for (TourismPhoto photo : photos) {
            if (photo.getType() == TourismPhotoType.COMUNIDAD) {
                hasCommunity = true;
                break;
            }
        }
        boolean empty = photos.isEmpty();
        binding.tvEmptyGallery.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.tvEmptyGalleryMessage.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvGallery.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.tvEmptyCommunity.setVisibility(
                !empty && !hasCommunity ? View.VISIBLE : View.GONE);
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        adapter = null;
    }
}
