package com.example.studentmanagement;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.studentmanagement.Adapter.StudentAdapter;
import com.example.studentmanagement.model.Student;
import com.example.studentmanagement.util.CsvHelper;
import com.example.studentmanagement.util.SessionManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class StudentListFragment extends Fragment {

    private static final String ALL_CLASSES = "All Classes";
    private static final String ALL_MAJORS = "All Majors";
    private static final String[] SORT_OPTIONS = {
            "Name (A-Z)",
            "Name (Z-A)",
            "GPA (High-Low)",
            "GPA (Low-High)",
            "Student ID (A-Z)",
            "Class (A-Z)"
    };

    private RecyclerView rvStudents;
    private TextView tvStudentCount, tvEmptyStudents;
    private EditText edtSearchStudent;
    private Spinner spnFilterClass, spnFilterMajor, spnSortStudent;
    private LinearLayout layoutImportExport;
    private MaterialButton btnImportStudents, btnExportStudents;
    private FloatingActionButton fabAddStudent;

    private FirebaseFirestore db;
    private ListenerRegistration studentsListener;
    private StudentAdapter adapter;
    private boolean canManageStudents;

    private final List<Student> allStudents = new ArrayList<>();
    private final List<Student> currentFilteredStudents = new ArrayList<>();
    private final List<String> classOptions = new ArrayList<>();
    private final List<String> majorOptions = new ArrayList<>();
    private ArrayAdapter<String> classAdapter;
    private ArrayAdapter<String> majorAdapter;
    private String selectedClass = ALL_CLASSES;
    private String selectedMajor = ALL_MAJORS;
    private int selectedSortIndex = 0;

    private final ActivityResultLauncher<String[]> importCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImportStudents);

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), this::handleExportStudents);

    public StudentListFragment() {
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rvStudents = view.findViewById(R.id.rvStudents);
        tvStudentCount = view.findViewById(R.id.tvStudentCount);
        tvEmptyStudents = view.findViewById(R.id.tvEmptyStudents);
        edtSearchStudent = view.findViewById(R.id.edtSearchStudent);
        spnFilterClass = view.findViewById(R.id.spnFilterClass);
        spnFilterMajor = view.findViewById(R.id.spnFilterMajor);
        spnSortStudent = view.findViewById(R.id.spnSortStudent);
        layoutImportExport = view.findViewById(R.id.layoutStudentImportExport);
        btnImportStudents = view.findViewById(R.id.btnImportStudents);
        btnExportStudents = view.findViewById(R.id.btnExportStudents);
        fabAddStudent = view.findViewById(R.id.fabAddStudent);

        String role = SessionManager.getUserRole(getContext());
        canManageStudents = SessionManager.canManageStudents(role);

        fabAddStudent.setVisibility(canManageStudents ? View.VISIBLE : View.GONE);
        layoutImportExport.setVisibility(canManageStudents ? View.VISIBLE : View.GONE);

        db = FirebaseFirestore.getInstance();
        adapter = new StudentAdapter(canManageStudents, new StudentAdapter.OnStudentActionListener() {
            @Override
            public void onClick(Student student) {
                Intent intent = new Intent(getContext(), StudentDetailActivity.class);
                intent.putExtra(StudentDetailActivity.EXTRA_STUDENT_ID, student.getId());
                startActivity(intent);
            }

            @Override
            public void onEdit(Student student) {
                showStudentFormDialog(student);
            }

            @Override
            public void onDelete(Student student) {
                confirmDeleteStudent(student);
            }
        });

        rvStudents.setLayoutManager(new LinearLayoutManager(getContext()));
        rvStudents.setAdapter(adapter);

        setupSpinners();
        setupListeners();
        listenStudents();
    }

    private void setupSpinners() {
        if (getContext() == null) return;
        classOptions.clear();
        classOptions.add(ALL_CLASSES);
        classAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_dropdown_item, classOptions);
        spnFilterClass.setAdapter(classAdapter);

        majorOptions.clear();
        majorOptions.add(ALL_MAJORS);
        majorAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_dropdown_item, majorOptions);
        spnFilterMajor.setAdapter(majorAdapter);

        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_dropdown_item, SORT_OPTIONS);
        spnSortStudent.setAdapter(sortAdapter);
    }

    private void setupListeners() {
        edtSearchStudent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilterAndSort();
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        AdapterView.OnItemSelectedListener filterListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (parent == spnFilterClass && position < classOptions.size()) {
                    selectedClass = classOptions.get(position);
                } else if (parent == spnFilterMajor && position < majorOptions.size()) {
                    selectedMajor = majorOptions.get(position);
                } else if (parent == spnSortStudent) {
                    selectedSortIndex = position;
                }
                applyFilterAndSort();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };

        spnFilterClass.setOnItemSelectedListener(filterListener);
        spnFilterMajor.setOnItemSelectedListener(filterListener);
        spnSortStudent.setOnItemSelectedListener(filterListener);

        fabAddStudent.setOnClickListener(v -> showStudentFormDialog(null));
        btnImportStudents.setOnClickListener(v -> importCsvLauncher.launch(new String[]{"text/*", "application/csv", "application/vnd.ms-excel"}));
        btnExportStudents.setOnClickListener(v -> exportCsvLauncher.launch("students_export.csv"));
    }

    private void listenStudents() {
        studentsListener = db.collection("students").addSnapshotListener((snapshots, error) -> {
            if (error != null || snapshots == null || !isAdded()) return;

            allStudents.clear();
            Set<String> classes = new TreeSet<>();
            Set<String> majors = new TreeSet<>();

            for (DocumentSnapshot doc : snapshots.getDocuments()) {
                Student s = doc.toObject(Student.class);
                if (s != null) {
                    s.setId(doc.getId());
                    allStudents.add(s);
                    if (s.getClassName() != null && !s.getClassName().trim().isEmpty()) {
                        classes.add(s.getClassName().trim());
                    }
                    if (s.getMajor() != null && !s.getMajor().trim().isEmpty()) {
                        majors.add(s.getMajor().trim());
                    }
                }
            }

            updateSpinnerOptions(classOptions, classAdapter, spnFilterClass, ALL_CLASSES, classes, selectedClass);
            updateSpinnerOptions(majorOptions, majorAdapter, spnFilterMajor, ALL_MAJORS, majors, selectedMajor);
            applyFilterAndSort();
        });
    }

    private void updateSpinnerOptions(List<String> options, ArrayAdapter<String> spinnerAdapter,
                                      Spinner spinner, String defaultAll, Set<String> newValues, String currentSelection) {
        options.clear();
        options.add(defaultAll);
        options.addAll(newValues);
        spinnerAdapter.notifyDataSetChanged();
        int idx = options.indexOf(currentSelection);
        spinner.setSelection(Math.max(0, idx), false);
    }

    private void applyFilterAndSort() {
        String query = edtSearchStudent.getText().toString().trim().toLowerCase(Locale.getDefault());
        currentFilteredStudents.clear();

        for (Student s : allStudents) {
            boolean matchesQuery = query.isEmpty()
                    || containsIgnoreCase(s.getFullName(), query)
                    || containsIgnoreCase(s.getStudentCode(), query)
                    || containsIgnoreCase(s.getEmail(), query)
                    || containsIgnoreCase(s.getPhone(), query)
                    || containsIgnoreCase(s.getClassName(), query)
                    || containsIgnoreCase(s.getMajor(), query);

            boolean matchesClass = ALL_CLASSES.equals(selectedClass)
                    || (s.getClassName() != null && s.getClassName().trim().equalsIgnoreCase(selectedClass));

            boolean matchesMajor = ALL_MAJORS.equals(selectedMajor)
                    || (s.getMajor() != null && s.getMajor().trim().equalsIgnoreCase(selectedMajor));

            if (matchesQuery && matchesClass && matchesMajor) {
                currentFilteredStudents.add(s);
            }
        }

        Comparator<Student> comparator;
        switch (selectedSortIndex) {
            case 1:
                comparator = (a, b) -> safeStr(b.getFullName()).compareToIgnoreCase(safeStr(a.getFullName()));
                break;
            case 2:
                comparator = (a, b) -> Double.compare(b.getGpa(), a.getGpa());
                break;
            case 3:
                comparator = (a, b) -> Double.compare(a.getGpa(), b.getGpa());
                break;
            case 4:
                comparator = (a, b) -> safeStr(a.getStudentCode()).compareToIgnoreCase(safeStr(b.getStudentCode()));
                break;
            case 5:
                comparator = (a, b) -> safeStr(a.getClassName()).compareToIgnoreCase(safeStr(b.getClassName()));
                break;
            case 0:
            default:
                comparator = (a, b) -> safeStr(a.getFullName()).compareToIgnoreCase(safeStr(b.getFullName()));
                break;
        }
        Collections.sort(currentFilteredStudents, comparator);

        adapter.submitList(currentFilteredStudents);
        tvStudentCount.setText(currentFilteredStudents.size() + " students");
        tvEmptyStudents.setVisibility(currentFilteredStudents.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showStudentFormDialog(@Nullable Student existing) {
        if (getContext() == null) return;
        boolean isEdit = existing != null;

        View formView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_student_form, null);
        EditText edtCode = formView.findViewById(R.id.edtStudentCode);
        EditText edtName = formView.findViewById(R.id.edtStudentFullName);
        EditText edtEmail = formView.findViewById(R.id.edtStudentEmail);
        EditText edtPhone = formView.findViewById(R.id.edtStudentPhone);
        EditText edtClass = formView.findViewById(R.id.edtStudentClass);
        EditText edtMajor = formView.findViewById(R.id.edtStudentMajor);
        EditText edtDob = formView.findViewById(R.id.edtStudentDob);
        EditText edtGpa = formView.findViewById(R.id.edtStudentGpa);

        if (isEdit) {
            edtCode.setText(existing.getStudentCode());
            edtName.setText(existing.getFullName());
            edtEmail.setText(existing.getEmail());
            edtPhone.setText(existing.getPhone());
            edtClass.setText(existing.getClassName());
            edtMajor.setText(existing.getMajor());
            edtDob.setText(existing.getDateOfBirth());
            edtGpa.setText(String.valueOf(existing.getGpa()));
        }

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setTitle(isEdit ? "Update Student" : "Add New Student")
                .setView(formView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        dialog.setOnShowListener(d -> {
            Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            btnSave.setOnClickListener(v -> {
                String code = edtCode.getText().toString().trim();
                String name = edtName.getText().toString().trim();
                String email = edtEmail.getText().toString().trim();
                String phone = edtPhone.getText().toString().trim();
                String className = edtClass.getText().toString().trim();
                String major = edtMajor.getText().toString().trim();
                String dob = edtDob.getText().toString().trim();
                String gpaStr = edtGpa.getText().toString().trim();

                if (code.isEmpty() || name.isEmpty() || email.isEmpty() || className.isEmpty()) {
                    Toast.makeText(getContext(), "Please fill in required fields (*)", Toast.LENGTH_SHORT).show();
                    return;
                }

                double gpa = 0.0;
                if (!gpaStr.isEmpty()) {
                    try {
                        gpa = Double.parseDouble(gpaStr);
                        if (gpa < 0.0 || gpa > 4.0) {
                            Toast.makeText(getContext(), "GPA must be between 0.0 and 4.0", Toast.LENGTH_SHORT).show();
                            return;
                        }
                    } catch (NumberFormatException e) {
                        Toast.makeText(getContext(), "Invalid GPA", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                btnSave.setEnabled(false);
                if (isEdit) {
                    Map<String, Object> updates = new HashMap<>();
                    updates.put("studentCode", code);
                    updates.put("fullName", name);
                    updates.put("email", email);
                    updates.put("phone", phone);
                    updates.put("className", className);
                    updates.put("major", major);
                    updates.put("dateOfBirth", dob);
                    updates.put("gpa", gpa);

                    db.collection("students").document(existing.getId()).update(updates)
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded()) {
                                    Toast.makeText(getContext(), "Student updated!", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                }
                            })
                            .addOnFailureListener(e -> {
                                btnSave.setEnabled(true);
                                if (isAdded()) {
                                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                } else {
                    DocumentReference docRef = db.collection("students").document();
                    Student newStudent = new Student(docRef.getId(), code, name, email, phone, className, major, dob, gpa);
                    docRef.set(newStudent)
                            .addOnSuccessListener(aVoid -> {
                                if (isAdded()) {
                                    Toast.makeText(getContext(), "Student added!", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                }
                            })
                            .addOnFailureListener(e -> {
                                btnSave.setEnabled(true);
                                if (isAdded()) {
                                    Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                }
                            });
                }
            });
        });

        dialog.show();
    }

    private void confirmDeleteStudent(Student student) {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Student")
                .setMessage("Delete student \"" + student.getFullName() + "\"?")
                .setPositiveButton("Delete", (dialog, which) ->
                        db.collection("students").document(student.getId()).delete()
                                .addOnSuccessListener(aVoid -> {
                                    if (isAdded()) {
                                        Toast.makeText(getContext(), "Student deleted", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    if (isAdded()) {
                                        Toast.makeText(getContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void handleImportStudents(@Nullable Uri uri) {
        if (uri == null || getContext() == null) return;
        try (InputStream is = getContext().getContentResolver().openInputStream(uri)) {
            if (is == null) return;
            List<Student> imported = CsvHelper.importStudents(is);
            if (imported.isEmpty()) {
                Toast.makeText(getContext(), "No valid student records found in CSV", Toast.LENGTH_SHORT).show();
                return;
            }
            WriteBatch batch = db.batch();
            for (Student s : imported) {
                DocumentReference ref = db.collection("students").document();
                s.setId(ref.getId());
                batch.set(ref, s);
            }
            batch.commit()
                    .addOnSuccessListener(aVoid -> {
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Imported " + imported.size() + " students!", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (isAdded()) {
                            Toast.makeText(getContext(), "Import failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        } catch (Exception e) {
            Toast.makeText(getContext(), "Cannot read CSV: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void handleExportStudents(@Nullable Uri uri) {
        if (uri == null || getContext() == null) return;
        try (OutputStream os = getContext().getContentResolver().openOutputStream(uri)) {
            if (os == null) return;
            CsvHelper.exportStudents(os, currentFilteredStudents);
            Toast.makeText(getContext(), "Exported " + currentFilteredStudents.size() + " students to CSV!", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean containsIgnoreCase(String field, String query) {
        return field != null && field.toLowerCase(Locale.getDefault()).contains(query);
    }

    private String safeStr(String s) {
        return s != null ? s : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (studentsListener != null) {
            studentsListener.remove();
        }
    }
}
