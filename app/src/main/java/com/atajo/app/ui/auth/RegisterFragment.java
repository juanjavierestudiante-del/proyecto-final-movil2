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
import com.atajo.app.data.user.UserValidationException;
import com.atajo.app.databinding.FragmentRegisterBinding;

public class RegisterFragment extends Fragment {

    private FragmentRegisterBinding binding;
    private UserRepository userRepository;
    private SessionManager sessionManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRegisterBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        userRepository = UserRepository.getInstance(requireContext());
        sessionManager = SessionManager.getInstance(requireContext());

        binding.btnBack.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.btnGoLogin.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigateUp());
        binding.btnRegister.setOnClickListener(v -> attemptRegister());
        binding.etPasswordConfirm.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptRegister();
                return true;
            }
            return false;
        });
    }

    private void attemptRegister() {
        if (binding == null) {
            return;
        }
        clearErrors();

        String name = text(binding.etName);
        String email = text(binding.etEmail);
        String phone = text(binding.etPhone);
        String password = text(binding.etPassword);
        String confirm = text(binding.etPasswordConfirm);

        if (name.length() < 3) {
            binding.tilName.setError(getString(R.string.auth_error_name));
            return;
        }
        if (password.length() < 6) {
            binding.tilPassword.setError(getString(R.string.auth_error_password));
            return;
        }
        if (!password.equals(confirm)) {
            binding.tilPasswordConfirm.setError(
                    getString(R.string.auth_error_password_mismatch));
            return;
        }

        try {
            User user = userRepository.register(name, email, phone, "", password);
            sessionManager.setActiveUser(user.getId());
            hideKeyboard();
            navigateToProfile();
        } catch (UserValidationException e) {
            switch (e.getReason()) {
                case NAME:
                    binding.tilName.setError(getString(R.string.auth_error_name));
                    break;
                case EMAIL:
                    binding.tilEmail.setError(getString(R.string.auth_error_email));
                    break;
                case EMAIL_TAKEN:
                    binding.tilEmail.setError(getString(R.string.auth_error_email_taken));
                    break;
                case PASSWORD:
                    binding.tilPassword.setError(getString(R.string.auth_error_password));
                    break;
                case PHONE:
                    binding.tilPhone.setError(getString(R.string.auth_error_phone));
                    break;
                default:
                    binding.tilEmail.setError(getString(R.string.auth_error_email));
                    break;
            }
        }
    }

    private void clearErrors() {
        binding.tilName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPhone.setError(null);
        binding.tilPassword.setError(null);
        binding.tilPasswordConfirm.setError(null);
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
