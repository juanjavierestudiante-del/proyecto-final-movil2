package com.atajo.app.ui.route;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.atajo.app.R;
import com.atajo.app.ml.AtajoIntelligence;
import com.atajo.app.ml.ModelSummary;
import com.atajo.app.routing.TransportType;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Presentacion academica del modelo. No es una pantalla de navegacion.
 */
public class ModelInfoBottomSheet extends BottomSheetDialogFragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_model_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        AtajoIntelligence intelligence = AtajoIntelligence.getInstance(requireContext());
        ModelSummary summary = intelligence.getSummary();

        TextView status = view.findViewById(R.id.tv_model_status);
        status.setText(summary.isActive()
                ? R.string.model_sheet_status_active
                : R.string.model_sheet_status_inactive);

        TextView name = view.findViewById(R.id.tv_model_name);
        name.setText(getString(R.string.model_sheet_model_format, summary.getModelName()));

        TextView reason = view.findViewById(R.id.tv_model_inactive_reason);
        if (summary.isActive() || summary.getInactiveReason().isEmpty()) {
            reason.setVisibility(View.GONE);
        } else {
            reason.setVisibility(View.VISIBLE);
            reason.setText(getString(R.string.model_sheet_inactive_reason_format,
                    summary.getInactiveReason()));
        }

        TextView dataset = view.findViewById(R.id.tv_model_dataset);
        dataset.setText(getString(R.string.model_sheet_dataset_format,
                summary.getDatasetSize(), summary.getTrainSize(), summary.getTestSize()));

        TextView metrics = view.findViewById(R.id.tv_model_metrics);
        metrics.setText(getString(R.string.model_sheet_metrics_format,
                summary.getTestMetrics().getMae(),
                summary.getTestMetrics().getRmse(),
                summary.getTestMetrics().getR2()));

        TextView mean = view.findViewById(R.id.tv_model_baseline_mean);
        mean.setText(getString(R.string.model_sheet_baseline_mean_format,
                summary.getMeanBaselineMetrics().getMae(),
                summary.getMeanBaselineMetrics().getR2()));

        TextView heuristic = view.findViewById(R.id.tv_model_baseline_heuristic);
        heuristic.setText(getString(R.string.model_sheet_baseline_heuristic_format,
                summary.getHeuristicBaselineMetrics().getMae(),
                summary.getHeuristicBaselineMetrics().getR2()));

        TextView conditions = view.findViewById(R.id.tv_model_conditions);
        String peak = summary.getConditions().isPeak()
                ? getString(R.string.model_sheet_yes) : getString(R.string.model_sheet_no);
        conditions.setText(getString(R.string.model_sheet_conditions_text, peak));

        TextView weightsTitle = view.findViewById(R.id.tv_model_weights_title);
        TextView weights = view.findViewById(R.id.tv_model_weights);
        TextView examplesTitle = view.findViewById(R.id.tv_model_examples_title);
        TextView exampleWalk = view.findViewById(R.id.tv_model_example_walk);
        TextView exampleMinibus = view.findViewById(R.id.tv_model_example_minibus);
        TextView exampleTeleferico = view.findViewById(R.id.tv_model_example_teleferico);
        TextView clamp = view.findViewById(R.id.tv_model_clamp);

        if (summary.isActive()) {
            weights.setText(summary.weightsAsText());
            exampleWalk.setText(getString(R.string.model_sheet_example_walk,
                    summary.predictExample(TransportType.WALK, 1000,
                            false, 0, summary.getConditions().isPeak())));
            exampleMinibus.setText(getString(R.string.model_sheet_example_minibus,
                    summary.predictExample(TransportType.MINIBUS, 2000,
                            true, 0, true)));
            exampleTeleferico.setText(getString(R.string.model_sheet_example_teleferico,
                    summary.predictExample(TransportType.TELEFERICO, 1000,
                            true, 0, summary.getConditions().isPeak())));
            clamp.setText(getString(R.string.model_sheet_clamp_format,
                    summary.getClampedCount()));
        } else {
            weightsTitle.setVisibility(View.GONE);
            weights.setVisibility(View.GONE);
            examplesTitle.setVisibility(View.GONE);
            exampleWalk.setVisibility(View.GONE);
            exampleMinibus.setVisibility(View.GONE);
            exampleTeleferico.setVisibility(View.GONE);
            clamp.setVisibility(View.GONE);
        }

        view.findViewById(R.id.btn_model_close).setOnClickListener(v -> dismiss());
    }
}
