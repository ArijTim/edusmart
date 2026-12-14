package com.edusmart.config;

import com.edusmart.assessment.*;
import com.edusmart.assessment.AssessmentDtos.OptionInput;
import com.edusmart.assessment.QuizService.QuestionDraft;
import com.edusmart.course.*;
import com.edusmart.lesson.LearningObjective;
import com.edusmart.lesson.LearningObjectiveRepository;
import com.edusmart.lesson.Lesson;
import com.edusmart.module.CourseModule;
import com.edusmart.module.CourseModuleRepository;
import com.edusmart.user.RoleName;
import com.edusmart.user.User;
import com.edusmart.user.UserRepository;
import com.edusmart.user.UserService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

/**
 * Demo content (APP_SEED_DEMO=true): accounts, categories, two courses with objectives and quizzes.
 * It creates NO student activity: progress, attempts and recommendations only come from real usage.
 */
@Component
@RequiredArgsConstructor
public class DemoDataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    public static final String DEMO_PASSWORD = "EduSmart2026";

    private final AppProperties props;
    private final UserRepository users;
    private final UserService userService;
    private final CourseCategoryRepository categories;
    private final CourseRepository courses;
    private final LearningObjectiveRepository objectives;
    private final QuizRepository quizzes;
    private final QuizService quizService;
    private final CourseModuleRepository modules;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!props.seedDemo() || users.existsByEmailIgnoreCase("admin@edusmart.dev")) {
            return;
        }
        userService.createUser("admin@edusmart.dev", DEMO_PASSWORD, "Amina", "Admin", RoleName.ADMIN);
        User teacher = userService.createUser("teacher@edusmart.dev", DEMO_PASSWORD, "Youssef", "Haddad", RoleName.TEACHER);
        userService.createUser("teacher2@edusmart.dev", DEMO_PASSWORD, "Claire", "Martin", RoleName.TEACHER);
        userService.createUser("student@edusmart.dev", DEMO_PASSWORD, "Sara", "Benali", RoleName.STUDENT);
        userService.createUser("student2@edusmart.dev", DEMO_PASSWORD, "Karim", "Ouali", RoleName.STUDENT);

        Map<String, CourseCategory> cats = new HashMap<>();
        for (String[] c : new String[][]{{"Programming", "programming", "Software development languages and practices"},
                {"Data Science", "data-science", "Data analysis, statistics and machine learning"},
                {"Web Development", "web-development", "Frontend and backend web technologies"}}) {
            CourseCategory cat = new CourseCategory();
            cat.setName(c[0]);
            cat.setSlug(c[1]);
            cat.setDescription(c[2]);
            cats.put(c[1], categories.save(cat));
        }

        Course java = course(teacher, cats.get("programming"), "Java Fundamentals",
                "Learn Java from variables to object-oriented design.",
                "A hands-on introduction to Java 17: syntax, control flow, classes, inheritance and polymorphism. "
                        + "Each module ends with a short formative quiz.", CourseDifficulty.BEGINNER);
        CourseModule m1 = module(java, "Getting started", "Syntax, variables and control flow", 0);
        Lesson l11 = lesson(m1, "Variables and types", JAVA_TYPES, 12, 0);
        Lesson l12 = lesson(m1, "Conditions and loops", JAVA_LOOPS, 15, 1);
        CourseModule m2 = module(java, "Object-oriented programming", "Classes, inheritance, polymorphism", 1);
        Lesson l21 = lesson(m2, "Classes and objects", JAVA_CLASSES, 15, 0);
        Lesson l22 = lesson(m2, "Inheritance", JAVA_INHERITANCE, 18, 1);
        Lesson l23 = lesson(m2, "Polymorphism", JAVA_POLY, 18, 2);
        CourseModule m3 = module(java, "Going further", "Interfaces and collections", 2);
        Lesson l31 = lesson(m3, "Interfaces", JAVA_INTERFACES, 15, 0);

        LearningObjective basics = objective(java, "BAS-1", "Use variables, types and control flow");
        LearningObjective oop1 = objective(java, "OOP-1", "Create classes and objects");
        LearningObjective oop2 = objective(java, "OOP-2", "Apply inheritance to reuse behaviour");
        LearningObjective oop3 = objective(java, "OOP-3", "Use polymorphism to write extensible code");
        LearningObjective oop4 = objective(java, "OOP-4", "Design with interfaces");
        oop1.getPrerequisites().add(basics);
        oop2.getPrerequisites().add(oop1);
        oop3.getPrerequisites().add(oop2);
        oop4.getPrerequisites().add(oop3);
        link(l11, basics); link(l12, basics); link(l21, oop1); link(l22, oop2); link(l23, oop3); link(l31, oop4);

        java.setStatus(CourseStatus.PUBLISHED);
        java.setPublishedAt(Instant.now());

        Quiz checkpoint = quizService.createAiDraft(java, m2, null, "OOP Checkpoint", Difficulty.MEDIUM, List.of(
                sc("What does the `new` keyword do in Java?", oop1, "It creates a new object (instance) of a class",
                        "It declares a new class", "It imports a package", "It defines a new method"),
                tf("A class can have several constructors with different parameter lists.", oop1, true),
                sc("Which keyword makes a class inherit from another class?", oop2, "extends",
                        "implements", "inherits", "super"),
                ms("Which statements about `super` are true?", oop2,
                        List.of("It can call the parent class constructor", "It can call an overridden parent method"),
                        List.of("It creates a new parent object", "It is only allowed in static methods")),
                tf("In Java a class can extend two classes at the same time.", oop2, false),
                sc("Which method implementation runs when an overridden method is called through a parent-type reference?",
                        oop3, "The one of the object's runtime class", "The one of the reference's declared type",
                        "The first one declared in the source file", "It is chosen randomly"),
                sa("What is the name of the mechanism that selects an overridden method at runtime? (two words)", oop3,
                        "dynamic dispatch", "dynamic binding", "late binding"),
                sc("Which annotation asks the compiler to check that a method really overrides a parent method?", oop3,
                        "@Override", "@Overload", "@Inherited", "@Super")));
        checkpoint.setSource(QuizSource.MANUAL);
        checkpoint.setDescription("Formative check of classes, inheritance and polymorphism.");
        checkpoint.setPassingScore(70);
        checkpoint.setMaxAttempts(3);
        checkpoint.setDurationMinutes(15);
        checkpoint.setShowAnswersAfterSubmit(true);
        checkpoint.setStatus(QuizStatus.PUBLISHED);
        checkpoint.setPublishedAt(Instant.now());

        Quiz advanced = quizService.createAiDraft(java, m3, null, "OOP Mastery Challenge", Difficulty.HARD, List.of(
                sc("Why should you program to an interface rather than an implementation?", oop4,
                        "It lets you swap implementations without changing client code", "It makes code run faster",
                        "It avoids writing constructors", "It is required by the compiler"),
                ms("Which are valid reasons to prefer composition over inheritance?", oop2,
                        List.of("It avoids tight coupling to a parent's implementation", "Behaviour can be changed at runtime"),
                        List.of("It removes the need for interfaces", "It is always faster")),
                tf("An interface in Java 17 can contain default methods.", oop4, true)));
        advanced.setSource(QuizSource.MANUAL);
        advanced.setKind(QuizKind.SUMMATIVE);
        advanced.setDescription("Advanced, summative challenge for students who master the OOP objectives.");
        advanced.setPassingScore(80);
        advanced.setMaxAttempts(1);
        advanced.setShowAnswersAfterSubmit(false);
        advanced.setStatus(QuizStatus.PUBLISHED);
        advanced.setPublishedAt(Instant.now());

        Course python = course(teacher, cats.get("data-science"), "Python for Data Analysis",
                "Explore and summarise datasets with Python and pandas.",
                "Load, clean and aggregate tabular data with pandas, then communicate results.", CourseDifficulty.INTERMEDIATE);
        CourseModule p1 = module(python, "pandas essentials", "DataFrames and aggregation", 0);
        Lesson pl1 = lesson(p1, "DataFrames", PANDAS_DF, 20, 0);
        Lesson pl2 = lesson(p1, "Grouping and aggregation", PANDAS_GROUP, 20, 1);
        LearningObjective pd1 = objective(python, "PD-1", "Load and inspect a DataFrame");
        LearningObjective pd2 = objective(python, "PD-2", "Aggregate data with groupby");
        pd2.getPrerequisites().add(pd1);
        link(pl1, pd1); link(pl2, pd2);
        python.setStatus(CourseStatus.PUBLISHED);
        python.setPublishedAt(Instant.now());

        log.info("Demo data created — accounts *@edusmart.dev / {} (development only)", DEMO_PASSWORD);
    }

    // ------------------------------------------------------------------ builders

    private Course course(User teacher, CourseCategory cat, String title, String summary, String description,
                          CourseDifficulty difficulty) {
        Course c = new Course();
        c.setTeacher(teacher);
        c.setCategory(cat);
        c.setTitle(title);
        c.setSummary(summary);
        c.setDescription(description);
        c.setDifficulty(difficulty);
        return courses.save(c);
    }

    private CourseModule module(Course c, String title, String description, int position) {
        CourseModule m = new CourseModule();
        m.setCourse(c);
        m.setTitle(title);
        m.setDescription(description);
        m.setPosition(position);
        c.getModules().add(m);
        return modules.save(m);   // persist now: lessons added later are cascaded at flush
    }

    private Lesson lesson(CourseModule m, String title, String content, int minutes, int position) {
        Lesson l = new Lesson();
        l.setModule(m);
        l.setTitle(title);
        l.setContent(content);
        l.setEstimatedMinutes(minutes);
        l.setPosition(position);
        m.getLessons().add(l);
        return l;
    }

    private LearningObjective objective(Course c, String code, String title) {
        LearningObjective o = new LearningObjective();
        o.setCourse(c);
        o.setCode(code);
        o.setTitle(title);
        return objectives.save(o);
    }

    private static void link(Lesson l, LearningObjective o) {
        l.getObjectives().add(o);
        o.getLessons().add(l);
    }

    private static QuestionDraft sc(String statement, LearningObjective o, String correct, String... wrong) {
        List<OptionInput> opts = new ArrayList<>();
        opts.add(new OptionInput(correct, true));
        for (String w : wrong) opts.add(new OptionInput(w, false));
        return new QuestionDraft(QuestionType.SINGLE_CHOICE, statement, "Correct answer: " + correct + ".",
                Difficulty.MEDIUM, BigDecimal.ONE, o.getId(), opts);
    }

    private static QuestionDraft ms(String statement, LearningObjective o, List<String> correct, List<String> wrong) {
        List<OptionInput> opts = new ArrayList<>();
        correct.forEach(c -> opts.add(new OptionInput(c, true)));
        wrong.forEach(w -> opts.add(new OptionInput(w, false)));
        return new QuestionDraft(QuestionType.MULTIPLE_SELECT, statement, "Correct: " + String.join("; ", correct) + ".",
                Difficulty.MEDIUM, BigDecimal.valueOf(2), o.getId(), opts);
    }

    private static QuestionDraft tf(String statement, LearningObjective o, boolean answer) {
        return new QuestionDraft(QuestionType.TRUE_FALSE, statement, "The statement is " + answer + ".", Difficulty.EASY,
                BigDecimal.ONE, o.getId(), List.of(new OptionInput("True", answer), new OptionInput("False", !answer)));
    }

    private static QuestionDraft sa(String statement, LearningObjective o, String... accepted) {
        return new QuestionDraft(QuestionType.SHORT_ANSWER, statement, "Accepted: " + String.join(", ", accepted) + ".",
                Difficulty.HARD, BigDecimal.ONE, o.getId(), Arrays.stream(accepted).map(a -> new OptionInput(a, true)).toList());
    }

    // ------------------------------------------------------------------ lesson content (Markdown)

    private static final String JAVA_TYPES = """
            Java is **statically typed**: every variable has a type known at compile time.

            ```java
            int age = 21;          // primitive integer
            double price = 9.99;   // primitive floating point
            boolean active = true;
            String name = "Sara";  // reference type
            ```

            Primitive types (`int`, `double`, `boolean`, `char`, …) hold values directly. Reference types such as
            `String` hold a reference to an object. Use `final` for values that must not change.
            """;
    private static final String JAVA_LOOPS = """
            Control flow decides which statements run.

            ```java
            if (score >= 70) { System.out.println("Passed"); } else { System.out.println("Try again"); }
            for (int i = 0; i < 3; i++) { System.out.println(i); }
            while (attempts < max) { attempts++; }
            ```

            Prefer the enhanced `for (String item : items)` loop to iterate over collections.
            """;
    private static final String JAVA_CLASSES = """
            A **class** is a blueprint; an **object** is an instance created with `new`.

            ```java
            public class Student {
                private final String name;
                public Student(String name) { this.name = name; }   // constructor
                public String getName() { return name; }
            }
            Student sara = new Student("Sara");
            ```

            Fields hold state, methods define behaviour, constructors initialise new objects. A class can declare
            several constructors with different parameters (overloading).
            """;
    private static final String JAVA_INHERITANCE = """
            **Inheritance** lets a class reuse and specialise another class with the `extends` keyword.

            ```java
            class Person { protected String name; String describe() { return name; } }
            class Teacher extends Person { String describe() { return "Teacher " + super.describe(); } }
            ```

            - A Java class extends **exactly one** class (single inheritance).
            - `super(...)` calls the parent constructor; `super.method()` calls the parent implementation.
            - Prefer composition when the relation is not a true "is-a".
            """;
    private static final String JAVA_POLY = """
            **Polymorphism** means one interface, many implementations. A variable of a parent type can refer to
            objects of different subclasses:

            ```java
            Person p = new Teacher();
            p.describe();   // runs Teacher.describe()
            ```

            The JVM selects the override of the object's **runtime class**: this is *dynamic dispatch* (also called
            dynamic or late binding). Annotate overriding methods with `@Override` so the compiler checks them.
            """;
    private static final String JAVA_INTERFACES = """
            An **interface** declares what a type can do, not how.

            ```java
            interface Gradable { double grade(); }
            class Quiz implements Gradable { public double grade() { return 0.85; } }
            ```

            A class can implement several interfaces. Since Java 8, interfaces may contain `default` methods.
            Programming to interfaces lets you swap implementations without changing client code.
            """;
    private static final String PANDAS_DF = """
            A **DataFrame** is a table with labelled columns.

            ```python
            import pandas as pd
            df = pd.read_csv("scores.csv")
            df.head(); df.info(); df.describe()
            ```

            Use `head()` to preview rows, `info()` for types and missing values, `describe()` for statistics.
            """;
    private static final String PANDAS_GROUP = """
            `groupby` splits data into groups, applies a function and combines the results.

            ```python
            df.groupby("course")["score"].mean()
            df.groupby(["course", "quiz"]).agg(avg=("score", "mean"), n=("score", "size"))
            ```
            """;
}
