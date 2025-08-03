package com.example.finalexam.Faculty;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.finalexam.R;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;
import java.util.Map;

public class StudentResponseAdapter extends RecyclerView.Adapter<StudentResponseAdapter.ResponseViewHolder> {
    private final List<Map<String, Object>> responses;

    public StudentResponseAdapter(List<Map<String, Object>> responses) {
        this.responses = responses;
    }

    @NonNull
    @Override
    public ResponseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_student_response, parent, false);
        return new ResponseViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ResponseViewHolder holder, int position) {
        Map<String, Object> response = responses.get(position);
        String studentId = (String) response.get("student_id");
        double score = (double) response.get("score");
        List<Map<String, Object>> answers = (List<Map<String, Object>>) response.get("answers");

        StringBuilder sb = new StringBuilder();
        sb.append("Student ID: ").append(studentId).append("\n");
        sb.append("Score: ").append(score).append("\n\n");

        if (answers != null) {
            for (Map<String, Object> ans : answers) {
                String qId = (String) ans.get("question_id");
                String selected = (String) ans.get("answer");
                sb.append("QID: ").append(qId).append("\nSelected: ").append(selected).append("\n\n");
            }
        }

        holder.tvResponse.setText(sb.toString());
    }

    @Override
    public int getItemCount() {
        return responses.size();
    }

    public static class ResponseViewHolder extends RecyclerView.ViewHolder {
        TextView tvResponse;

        public ResponseViewHolder(@NonNull View itemView) {
            super(itemView);
            tvResponse = itemView.findViewById(R.id.tvStudentResponse);
        }
    }
}
