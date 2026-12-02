package com.atajo.app.ui.profile;

import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.data.tourism.TourismPhotoRepository;
import com.atajo.app.data.user.ProfilePhotoStore;
import com.atajo.app.data.user.SessionManager;
import com.atajo.app.data.user.User;
import com.atajo.app.data.user.UserRepository;
import com.atajo.app.data.user.UserValidationException;
import com.atajo.app.databinding.FragmentProfileBinding;
import com.atajo.app.models.Place;
import com.atajo.app.models.TourismPhoto;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private UserRepository userRepository;
    private SessionManager sessionManager;
    private ProfilePhotoStore photoStore;
    private TourismPhotoRepository tourismPhotoRepository;
    private PlaceRepository placeRepository;
    private ContributionAdapter contributionAdapter;
    private User currentUser;
    private boolean savingPhoto;

    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) {
                    savePhoto(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        userRepository = UserRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());
        photoStore = new ProfilePhotoStore(requireContext());
        tourismPhotoRepository = TourismPhotoRepository.getInstance(requireContext());
        placeRepository = PlaceRepository.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.btnSave.setOnClickListener(v -> saveProfile());
        binding.btnChangePhoto.setOnClickListener(v -> launchPhotoPicker());
        binding.ivAvatar.setOnClickListener(v -> launchPhotoPicker());
        binding.btnRemovePhoto.setOnClickListener(v -> confirmRemovePhoto());
        binding.btnLogout.setOnClickListener(v -> confirmLogout());

        contributionAdapter = new ContributionAdapter(item ->
                openGallery(item.getPhoto().getPlaceId()));
        binding.rvContributions.setLayoutManager(new LinearLayoutManager(
                requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvContributions.setAdapter(contributionAdapter);

        loadProfile();
        loadContributions();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null && currentUser != null) {
            User refreshed = userRepository.findById(currentUser.getId());
            if (refreshed != null) {
                currentUser = refreshed;
                refreshAvatar(refreshed);
            }
            loadContributions();
        }
    }

    private void loadProfile() {
        String userId = sessionManager.getActiveUserId();
        User user = userId != null ? userRepository.findById(userId) : null;
        if (user == null) {
            redirectToLogin();
            return;
        }
        currentUser = user;
        binding.tvName.setText(user.getFullName());
        binding.tvEmail.setText(user.getEmail());
        binding.etName.setText(user.getFullName());
        binding.etEmail.setText(user.getEmail());
        binding.etPhone.setText(user.getPhone());
        binding.etZone.setText(user.getZone());
        binding.btnRemovePhoto.setEnabled(user.getPhotoFileName() != null);
        refreshAvatar(user);
    }

    private void refreshAvatar(User user) {
        Bitmap bitmap = user.getPhotoFileName() != null
                ? photoStore.load(user.getId(), user.getPhotoFileName())
                : null;
        if (bitmap != null) {
            binding.ivAvatar.setPadding(0, 0, 0, 0);
            binding.ivAvatar.setImageTintList(null);
            binding.ivAvatar.setImageBitmap(bitmap);
        } else {
            int size = Math.round(96 * getResources().getDisplayMetrics().density);
            Bitmap initials = AvatarRenderer.initials(requireContext(),
                    user.getFullName(), size);
            binding.ivAvatar.setPadding(0, 0, 0, 0);
            binding.ivAvatar.setImageTintList(null);
            binding.ivAvatar.setImageBitmap(initials);
        }
    }

    private void saveProfile() {
        if (binding == null || currentUser == null) {
            return;
        }
        binding.tilName.setError(null);
        binding.tilPhone.setError(null);
        try {
            User updated = userRepository.updateProfile(currentUser.getId(),
                    text(binding.etName), text(binding.etPhone), text(binding.etZone));
            if (updated == null) {
                redirectToLogin();
                return;
            }
            currentUser = updated;
            binding.tvName.setText(updated.getFullName());
            binding.tvEmail.setText(updated.getEmail());
            binding.etName.setText(updated.getFullName());
            binding.etPhone.setText(updated.getPhone());
            binding.etZone.setText(updated.getZone());
            showSnackbar(R.string.profile_saved);
        } catch (UserValidationException e) {
            if (e.getReason() == UserValidationException.Reason.NAME) {
                binding.tilName.setError(getString(R.string.auth_error_name));
            } else if (e.getReason() == UserValidationException.Reason.PHONE) {
                binding.tilPhone.setError(getString(R.string.auth_error_phone));
            }
        }
    }

    private void launchPhotoPicker() {
        if (savingPhoto) {
            return;
        }
        photoPicker.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void savePhoto(Uri uri) {
        if (binding == null || currentUser == null || savingPhoto) {
            return;
        }
        savingPhoto = true;
        setPhotoButtonsEnabled(false);

        String userId = currentUser.getId();
        photoStore.saveAsync(userId, uri, new ProfilePhotoStore.Callback() {
            @Override
            public void onSaved(String fileName) {
                if (!isAdded() || binding == null) {
                    return;
                }
                savingPhoto = false;
                User updated = userRepository.updatePhoto(userId, fileName);
                if (updated != null) {
                    currentUser = updated;
                    refreshAvatar(updated);
                }
                setPhotoButtonsEnabled(true);
                showSnackbar(R.string.profile_photo_saved);
            }

            @Override
            public void onError(Exception error) {
                if (!isAdded() || binding == null) {
                    return;
                }
                savingPhoto = false;
                setPhotoButtonsEnabled(true);
                showSnackbar(R.string.profile_photo_error);
            }
        });
    }

    private void setPhotoButtonsEnabled(boolean enabled) {
        if (binding == null) {
            return;
        }
        binding.btnChangePhoto.setEnabled(enabled);
        binding.ivAvatar.setEnabled(enabled);
        binding.btnRemovePhoto.setEnabled(enabled && currentUser != null
                && currentUser.getPhotoFileName() != null);
    }

    private void confirmRemovePhoto() {
        if (currentUser == null || currentUser.getPhotoFileName() == null) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_remove_photo_title)
                .setMessage(R.string.profile_remove_photo_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_confirm, (dialog, which) -> removePhoto())
                .show();
    }

    private void removePhoto() {
        if (currentUser == null) {
            return;
        }
        String fileName = currentUser.getPhotoFileName();
        photoStore.delete(currentUser.getId(), fileName);
        User updated = userRepository.removePhoto(currentUser.getId());
        if (updated != null) {
            currentUser = updated;
            refreshAvatar(updated);
            binding.btnRemovePhoto.setEnabled(false);
            showSnackbar(R.string.profile_photo_removed);
        }
    }

    private void loadContributions() {
        if (binding == null || currentUser == null || contributionAdapter == null) {
            return;
        }
        List<TourismPhoto> photos = tourismPhotoRepository.getByUser(currentUser.getId());
        List<ContributionAdapter.Item> items = new ArrayList<>();
        for (TourismPhoto photo : photos) {
            Place place = placeRepository.findById(photo.getPlaceId());
            items.add(new ContributionAdapter.Item(photo,
                    place != null ? place.getName() : photo.getPlaceId()));
        }
        contributionAdapter.setItems(items);
        boolean empty = items.isEmpty();
        binding.tvContributionsCount.setText(getString(
                R.string.profile_contributions_count, items.size()));
        binding.tvContributionsCount.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.tvContributionsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvContributions.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void openGallery(String placeId) {
        if (placeId == null || placeId.isEmpty()) {
            return;
        }
        Bundle args = new Bundle();
        args.putString("placeId", placeId);
        NavHostFragment.findNavController(this).navigate(R.id.placeGalleryFragment, args);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_logout_title)
                .setMessage(R.string.profile_logout_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_confirm, (dialog, which) -> logout())
                .show();
    }

    private void logout() {
        sessionManager.clear();
        NavController navController = NavHostFragment.findNavController(this);
        if (!navController.popBackStack(R.id.homeFragment, false)) {
            navController.navigate(R.id.homeFragment);
        }
    }

    private void redirectToLogin() {
        sessionManager.clear();
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.profileFragment, true)
                .build();
        NavHostFragment.findNavController(this)
                .navigate(R.id.loginFragment, null, options);
    }

    private String text(EditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void showSnackbar(int messageRes) {
        if (binding == null) {
            return;
        }
        Snackbar.make(binding.getRoot(), messageRes, Snackbar.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        currentUser = null;
        savingPhoto = false;
        contributionAdapter = null;
    }
}
