package com.example.studentmanagement.Adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.studentmanagement.HomeFragment;
import com.example.studentmanagement.ProfileFragment;
import com.example.studentmanagement.StudentListFragment;
import com.example.studentmanagement.UserListFragment;

public class MainPagerAdapter extends FragmentStateAdapter {
    public MainPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return new HomeFragment();

            case 1:
                return new StudentListFragment();

            case 2:
                return new UserListFragment();

            case 3:
                return new ProfileFragment();

            default:
                throw new IllegalArgumentException(
                        "Invalid tab position: " + position);
        }
    }

    @Override
    public int getItemCount() {
        return 4;
    }
}
