package com.atajo.app.ui.home;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.data.images.RemoteImageLoader;
import com.atajo.app.data.tourism.TourismPhotoRepository;
import com.atajo.app.data.user.ProfilePhotoStore;
import com.atajo.app.data.user.SessionManager;
import com.atajo.app.data.user.User;
import com.atajo.app.data.user.UserRepository;
import com.atajo.app.databinding.FragmentHomeBinding;
import com.atajo.app.models.Place;
import com.atajo.app.models.TourismPhoto;
import com.atajo.app.ui.profile.AvatarRenderer;
import com.atajo.app.ui.tourism.PlaceAdapter;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private UserRepository userRepository;
    private SessionManager sessionManager;
    private ProfilePhotoStore photoStore;
    private TourismPhotoRepository photoRepository;
    private PlaceAdapter featuredAdapter;
    private boolean heroPhotoVisible;
    private boolean heroPhotoLoading;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        userRepository = UserRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());
        photoStore = new ProfilePhotoStore(requireContext());
        photoRepository = TourismPhotoRepository.getInstance(requireContext());

        featuredAdapter = new PlaceAdapter(
                R.layout.item_place_featured,
                PlaceRepository.getInstance(requireContext()).getFeatured(),
                place -> navigateToPlace(place.getId()),
                place -> photoRepository.getCoverPhoto(place.getId()));

        binding.rvFeatured.setLayoutManager(
                new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        binding.rvFeatured.setAdapter(featuredAdapter);

        loadHeroPhoto();

        binding.cardRoute.setOnClickListener(v -> navigateTo(R.id.routeFragment));
        binding.cardTourism.setOnClickListener(v -> navigateTo(R.id.tourismFragment));
        binding.btnSeeAll.setOnClickListener(v -> navigateTo(R.id.tourismFragment));
        binding.btnProfile.setOnClickListener(v -> openAccount());

        refreshProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            refreshProfile();
            if (!heroPhotoVisible && !heroPhotoLoading) {
                loadHeroPhoto();
            }
        }
        if (featuredAdapter != null) {
            featuredAdapter.notifyDataSetChanged();
        }
    }

    private void openAccount() {
        User user = currentUser();
        NavController navController = NavHostFragment.findNavController(this);
        navController.navigate(user != null ? R.id.profileFragment : R.id.loginFragment);
    }

    private User currentUser() {
        String userId = sessionManager.getActiveUserId();
        if (userId == null) {
            return null;
        }
        User user = userRepository.findById(userId);
        if (user == null) {
            // La sesión apunta a un usuario que ya no existe.
            sessionManager.clear();
        }
        return user;
    }

    private void refreshProfile() {
        User user = currentUser();
        Bitmap bitmap = null;
        if (user != null && user.getPhotoFileName() != null) {
            bitmap = photoStore.load(user.getId(), user.getPhotoFileName());
        }
        if (bitmap != null) {
            int padding = 0;
            binding.btnProfile.setPadding(padding, padding, padding, padding);
            binding.btnProfile.setImageTintList(null);
            binding.btnProfile.setImageBitmap(bitmap);
        } else if (user != null) {
            int size = Math.round(44 * getResources().getDisplayMetrics().density);
            Bitmap initials = AvatarRenderer.initials(requireContext(),
                    user.getFullName(), size);
            binding.btnProfile.setPadding(0, 0, 0, 0);
            binding.btnProfile.setImageTintList(null);
            binding.btnProfile.setImageBitmap(initials);
        } else {
            showAvatarPlaceholder();
        }
        binding.btnProfile.setContentDescription(getString(
                user != null ? R.string.home_profile_open : R.string.home_profile_login));
    }

    private void showAvatarPlaceholder() {
        int padding = Math.round(9 * getResources().getDisplayMetrics().density);
        binding.btnProfile.setPadding(padding, padding, padding, padding);
        binding.btnProfile.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(requireContext(), R.color.brand_teal_dark)));
        binding.btnProfile.setImageResource(R.drawable.ic_person);
    }

    /**
     * Hero con una fotografia oficial real. Si no hay red, la foto falla o
     * faltan autor/licencia, se conserva el gradiente sin inventar creditos.
     */
    private void loadHeroPhoto() {
        if (binding == null) {
            return;
        }
        java.util.List<Place> featured =
                PlaceRepository.getInstance(requireContext()).getFeatured();
        if (featured.isEmpty()) {
            return;
        }
        TourismPhoto cover = photoRepository.getCoverPhoto(featured.get(0).getId());
        if (cover == null || !cover.isOfficial()) {
            return;
        }
        String author = cover.getAuthor().trim();
        String license = cover.getLicense().trim();
        if (author.isEmpty() || license.isEmpty()) {
            return;
        }
        heroPhotoLoading = true;
        RemoteImageLoader.getInstance(requireContext()).loadThumbnail(cover,
                binding.ivHeroPhoto, R.drawable.bg_placeholder_place,
                new RemoteImageLoader.Callback() {
                    @Override
                    public void onLoaded() {
                        if (binding == null) {
                            return;
                        }
                        heroPhotoLoading = false;
                        heroPhotoVisible = true;
                        binding.ivHeroPhoto.setVisibility(View.VISIBLE);
                        binding.tvHeroCredit.setText(getString(
                                R.string.home_hero_credit_format, author, license));
                        binding.tvHeroCredit.setVisibility(View.VISIBLE);
                    }

                    @Override
                    public void onError() {
                        if (binding == null) {
                            return;
                        }
                        heroPhotoLoading = false;
                        heroPhotoVisible = false;
                        binding.ivHeroPhoto.setVisibility(View.GONE);
                        binding.tvHeroCredit.setVisibility(View.GONE);
                    }
                });
    }

    private void navigateTo(int destinationId) {
        NavController navController = NavHostFragment.findNavController(this);
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(R.id.homeFragment, false)
                .build();
        navController.navigate(destinationId, null, options);
    }

    private void navigateToPlace(String placeId) {
        Bundle args = new Bundle();
        args.putString("placeId", placeId);
        NavHostFragment.findNavController(this).navigate(R.id.placeDetailFragment, args);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
        featuredAdapter = null;
        photoRepository = null;
        heroPhotoVisible = false;
        heroPhotoLoading = false;
    }
}
