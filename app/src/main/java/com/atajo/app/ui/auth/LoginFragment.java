package com.atajo.app.ui.auth;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.atajo.app.R;
import com.atajo.app.data.user.SessionManager;
import com.atajo.app.data.user.User;
import com.atajo.app.data.user.UserRepository;
import com.atajo.app.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private UserRepository userRepository;
    private SessionManager sessionManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        userRepository = UserRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.btnGoRegister.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.registerFragment));
        binding.btnLogin.setOnClickListener(v -> attemptLogin());
        binding.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });
    }

    private void attemptLogin() {
        if (binding == null) {
            return;
        }
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        String email = text(binding.etEmail);
        String password = text(binding.etPassword);

        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.auth_error_email));
            return;
        }
        if (password.isEmpty()) {
            binding.tilPassword.setError(getString(R.string.auth_error_password));
            return;
        }

        User user = userRepository.login(email, password);
        if (user == null) {
            binding.tilPassword.setError(getString(R.string.auth_error_credentials));
            return;
        }

        sessionManager.setActiveUser(user.getId());
        hideKeyboard();
        navigateToProfile();
    }

    private void navigateToProfile() {
        NavOptions options = new NavOptions.Builder()
                .setPopUpTo(R.id.loginFragment, true)
                .build();
        NavHostFragment.findNavController(this)
                .navigate(R.id.profileFragment, null, options);
    }

    private String text(EditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void hideKeyboard() {
        View focus = requireActivity().getCurrentFocus();
        if (focus == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager)
                requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
