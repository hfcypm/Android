package com.example.androidmodernlab.case01;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.androidmodernlab.databinding.FragmentCase01JavaBinding;

import java.util.Arrays;
import java.util.List;

/**
 * Java counterpart for Case 01. The Fragment binding is cleared with the View lifecycle.
 */
public final class Case01JavaFragment extends Fragment {
    private FragmentCase01JavaBinding binding;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = FragmentCase01JavaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);
        List<String> products = Arrays.asList(
                "View Binding lifecycle",
                "Java Fragment binding",
                "RecyclerView ViewHolder binding"
        );
        binding.productList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.productList.setAdapter(new Case01ProductAdapter(products));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
