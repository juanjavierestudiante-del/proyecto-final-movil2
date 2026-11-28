package com.atajo.app.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.atajo.app.R;
import com.atajo.app.data.PlaceRepository;
import com.atajo.app.databinding.FragmentHomeBinding;
import com.atajo.app.ui.tourism.PlaceAdapter;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;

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

        PlaceAdapter featuredAdapter = new PlaceAdapter(
                R.layout.item_place_featured,
                PlaceRepository.getInstance(requireContext()).getFeatured(),
                place -> navigateToPlace(place.getId()));

        binding.rvFeatured.setLayoutManager(
                new LinearLayoutManager(requireContext(), RecyclerView.HORIZONTAL, false));
        binding.rvFeatured.setAdapter(featuredAdapter);

        binding.cardRoute.setOnClickListener(v -> navigateTo(R.id.routeFragment));
        binding.cardTourism.setOnClickListener(v -> navigateTo(R.id.tourismFragment));
        binding.btnSeeAll.setOnClickListener(v -> navigateTo(R.id.tourismFragment));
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
    }
}
