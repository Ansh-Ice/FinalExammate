package com.example.finalexam.Faculty;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.R;

import java.util.List;
import java.util.Map;

public class QuizResultAdapter extends RecyclerView.Adapter<QuizResultAdapter.ViewHolder> {

    private final List<Map<String, Object>> results;

    public QuizResultAdapter(List<Map<String, Object>> results) {
        this.results = results;
    }

    @NonNull
    @Override
    public QuizResultAdapter.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_quiz_result2, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull QuizResultAdapter.ViewHolder holder, int position) {
        Map<String, Object> result = results.get(position);
        holder.tvStudentId.setText("Student ID: " + result.get("student_id"));
        holder.tvScore.setText("Score: " + result.get("score"));
        holder.tvSubmissionTime.setText("Submitted at: " + result.get("submission_time"));
    }

    @Override
    public int getItemCount() {
        return results.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvStudentId, tvScore, tvSubmissionTime;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvStudentId = itemView.findViewById(R.id.tvStudentId);
            tvScore = itemView.findViewById(R.id.tvScore);
            tvSubmissionTime = itemView.findViewById(R.id.tvSubmissionTime);
        }
    }
}
