package com.example.finalexam.Faculty;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class QuizResultPagerAdapter extends FragmentStateAdapter {
    private final String quizId;

    public QuizResultPagerAdapter(@NonNull FragmentActivity fragmentActivity, String quizId) {
        super(fragmentActivity);
        this.quizId = quizId;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        Bundle bundle = new Bundle();
        bundle.putString("quiz_id", quizId);

        switch (position) {
            case 0:
                QuizOverviewFragment overview = new QuizOverviewFragment(quizId);
                overview.setArguments(bundle);
                return overview;
            case 1:
                QuestionStatsFragment stats = new QuestionStatsFragment(quizId);
                stats.setArguments(bundle);
                return stats;
            case 2:
                StudentResponsesFragment responses = new StudentResponsesFragment(quizId);
                responses.setArguments(bundle);
                return responses;
            default:
                return new Fragment(); // fallback
        }
    }

    @Override
    public int getItemCount() {
        return 3;
    }
}
