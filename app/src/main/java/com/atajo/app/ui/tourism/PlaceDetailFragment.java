package com.atajo.app.ui.tourism;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.databinding.FragmentPlaceDetailBinding;
import com.atajo.app.models.Place;
import com.google.android.material.chip.Chip;

import java.util.Locale;

public class PlaceDetailFragment extends Fragment {

    private FragmentPlaceDetailBinding binding;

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
        Place place = placeId != null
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

        binding.ivHero.setImageResource(place.getImageResId());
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
    }
}
