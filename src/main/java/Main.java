import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    static class Job {
        int jobId;
        Process process;
        String command;

        Job(int jobId, Process process, String command) {
            this.jobId = jobId;
            this.process = process;
            this.command = command;
        }
    }

    private static List<String> parseCommand(String input) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;
        boolean inDoubleQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);

            if (c == '\'' && !inDoubleQuotes) {
                inSingleQuotes = !inSingleQuotes;
                continue;
            }

            if (c == '"' && !inSingleQuotes) {
                inDoubleQuotes = !inDoubleQuotes;
                continue;
            }

            if (c == '\\') {
                // handle escapes depending on context
                if (inSingleQuotes) {
                    // backslash is literal inside single quotes
                    current.append('\\');
                    continue;
                }

                if (inDoubleQuotes) {
                    if (i + 1 < input.length()) {
                        char next = input.charAt(i + 1);
                        if (next == '"') {
                            current.append('"');
                            i++;
                            continue;
                        }
                        if (next == '\\') {
                            current.append('\\');
                            i++;
                            continue;
                        }
                        // keep the backslash if not a special escape
                        current.append('\\');
                        continue;
                    }
                    current.append('\\');
                    continue;
                }

                // outside quotes: treat as escape for next char
                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    i++;
                }
                continue;
            }

            if (Character.isWhitespace(c) && !inSingleQuotes && !inDoubleQuotes) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens;
    }

    private static void ensureParentAndFileExists(File f) throws IOException {
        File parent = f.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs()) {
                throw new IOException("Failed to create directories: " + parent.getAbsolutePath());
            }
        }
        if (!f.exists()) {
            if (!f.createNewFile()) {
                throw new IOException("Failed to create file: " + f.getAbsolutePath());
            }
        }
    }

    private static File resolveRedirectFile(File currentDirectory, String path) throws IOException {
        if (path == null) return null;
        File f = path.startsWith(File.separator) ? new File(path) : new File(currentDirectory, path);
        return f.getCanonicalFile();
    }

    public static void main(String[] args) throws Exception {
        Scanner scanner = new Scanner(System.in);
File currentDirectory = new File(System.getProperty("user.dir"));

List<Job> jobs = new ArrayList<>();


       while (true) {

    // AUTO REAP HERE

    List<Job> autoRemove = new ArrayList<>();

    for (Job job : jobs) {

        boolean finished;

        try {
            job.process.exitValue();
            finished = true;
        } catch (IllegalThreadStateException e) {
            finished = false;
        }

        if (finished) {

            String cmdText = job.command;

            if (cmdText.endsWith(" &")) {
                cmdText = cmdText.substring(0, cmdText.length() - 2);
            }

            System.out.printf(
                "[%d]+ %-24s %s%n",
                job.jobId,
                "Done",
                cmdText
            );

            autoRemove.add(job);
        }
    }

    jobs.removeAll(autoRemove);

    System.out.print("$ ");

   


            String commandLine = scanner.nextLine();
            if (commandLine == null) {
                break;
            }

            if (commandLine.trim().isEmpty()) {
                continue;
            }

           List<String> parsed = parseCommand(commandLine); 

           if (parsed.contains("|")) {

    List<List<String>> commands = new ArrayList<>();
    List<String> current = new ArrayList<>();

    for (String token : parsed) {
        if ("|".equals(token)) {
            commands.add(current);
            current = new ArrayList<>();
        } else {
            current.add(token);
        }
    }

    commands.add(current);

    List<Process> processes = new ArrayList<>();

    Process previous = null;

    for (int i = 0; i < commands.size(); i++) {

    List<String> command = commands.get(i);

    if ("type".equals(command.get(0))) {

       if (command.size() < 2) {
    continue;
}

String target = command.get(1);

        if ("echo".equals(target)
                || "exit".equals(target)
                || "type".equals(target)
                || "pwd".equals(target)
                || "cd".equals(target)
                || "jobs".equals(target)) {

            System.out.println(target + " is a shell builtin");

        } else {
            System.out.println(target + ": not found");
        }

        for (Process proc : processes) {
    proc.destroy();
}

processes.clear();
continue;
    }

    if ("echo".equals(command.get(0))) {

    StringBuilder text = new StringBuilder();

    for (int j = 1; j < command.size(); j++) {
        if (j > 1) text.append(" ");
        text.append(command.get(j));
    }

    ProcessBuilder echoPb =
        new ProcessBuilder("sh", "-c",
            "printf '%s\\n' \"" + text.toString() + "\"");

    echoPb.directory(currentDirectory);

    Process p = echoPb.start();

    processes.add(p);
    previous = p;

    continue;
}

    ProcessBuilder pb = new ProcessBuilder(command);
    pb.directory(currentDirectory);

    Process p = pb.start();

        if (previous != null) {

    Process prev = previous;
    Process curr = p;

    new Thread(() -> {
        try {

            byte[] buffer = new byte[8192];
            int n;

            while ((n = prev.getInputStream().read(buffer)) != -1) {
                curr.getOutputStream().write(buffer, 0, n);
                curr.getOutputStream().flush();
            }

            curr.getOutputStream().close();

        } catch (Exception ignored) {
        }
    }).start();
}

        processes.add(p);
        previous = p;
    }
    if (processes.isEmpty()) {
    continue;
}

    for (Process p : processes) {
    new Thread(() -> {
        try (Scanner sc = new Scanner(p.getErrorStream())) {
            while (sc.hasNextLine()) {
                System.out.println(sc.nextLine());
            }
        }
    }).start();
}

Process last = processes.get(processes.size() - 1);

Thread stdoutThread = new Thread(() -> {
    try {

        byte[] buffer = new byte[8192];
        int n;

        while ((n = last.getInputStream().read(buffer)) != -1) {
            System.out.write(buffer, 0, n);
        }

        System.out.flush();

    } catch (Exception ignored) {
    }
});

stdoutThread.start();

for (Process p : processes) {
    p.waitFor();
}

stdoutThread.join();

    continue;
}

String redirectFile = null;
String errorRedirectFile = null;
boolean appendOut = false;
boolean appendErr = false;

boolean runInBackground = false;

if (!parsed.isEmpty()) {

    String last = parsed.get(parsed.size() - 1);

    if ("&".equals(last)) {

        runInBackground = true;
        parsed.remove(parsed.size() - 1);
    }
}

            // Support parsing of >>, 1>>, 2>> and keep other tokens as command
            List<String> cmdParts = new ArrayList<>();
            for (int i = 0; i < parsed.size(); i++) {
                String t = parsed.get(i);
                if (">".equals(t) || "1>".equals(t)) {
                    if (i + 1 < parsed.size()) redirectFile = parsed.get(++i);
                } else if (">>".equals(t) || "1>>".equals(t)) {
                    appendOut = true;
                    if (i + 1 < parsed.size()) redirectFile = parsed.get(++i);
                } else if ("2>".equals(t)) {
                    if (i + 1 < parsed.size()) errorRedirectFile = parsed.get(++i);
                } else if ("2>>".equals(t)) {
                    appendErr = true;
                    if (i + 1 < parsed.size()) errorRedirectFile = parsed.get(++i);
                } else {
                    cmdParts.add(t);
                }
            }
            parsed = cmdParts;

            for (int i = 0; i < parsed.size(); i++) {
                String t = parsed.get(i);
                if (">".equals(t) || "1>".equals(t)) {
                    if (i + 1 < parsed.size()) {
                        redirectFile = parsed.get(i + 1);
                    }
                    parsed = new ArrayList<>(parsed.subList(0, i));
                    break;
                }
                if ("2>".equals(t)) {
                    if (i + 1 < parsed.size()) {
                        errorRedirectFile = parsed.get(i + 1);
                    }
                    parsed = new ArrayList<>(parsed.subList(0, i));
                    break;
                }
            }

            if (parsed.isEmpty()) {
                continue;
            }

            String cmd = parsed.get(0);

            if ("exit".equals(cmd)) {
                break;
            }

            if ("echo".equals(cmd)) {
                StringBuilder outSb = new StringBuilder();
                for (int i = 1; i < parsed.size(); i++) {
                    if (i > 1) outSb.append(' ');
                    outSb.append(parsed.get(i));
                }
                String out = outSb.toString();

                if (errorRedirectFile != null) {
                    File errFile = resolveRedirectFile(currentDirectory, errorRedirectFile);
                    ensureParentAndFileExists(errFile);
                    if (appendErr) {
                        Files.writeString(errFile.toPath(), "", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    } else {
                        Files.writeString(errFile.toPath(), "", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                    }
                }

                if (redirectFile != null) {
                    File outFile = resolveRedirectFile(currentDirectory, redirectFile);
                    ensureParentAndFileExists(outFile);
                    if (appendOut) {
                        Files.writeString(outFile.toPath(), out + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    } else {
                        Files.writeString(outFile.toPath(), out + "\n", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                    }
                } else {
                    System.out.println(out);
                }

                continue;
            }

            if ("pwd".equals(cmd)) {
                String out = currentDirectory.getCanonicalPath();

                if (errorRedirectFile != null) {
                    File errFile = resolveRedirectFile(currentDirectory, errorRedirectFile);
                    ensureParentAndFileExists(errFile);
                    if (appendErr) {
                        Files.writeString(errFile.toPath(), "", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    } else {
                        Files.writeString(errFile.toPath(), "", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                    }
                }

                if (redirectFile != null) {
                    File outFile = resolveRedirectFile(currentDirectory, redirectFile);
                    ensureParentAndFileExists(outFile);
                    if (appendOut) {
                        Files.writeString(outFile.toPath(), out + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                    } else {
                        Files.writeString(outFile.toPath(), out + "\n", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
                    }
                } else {
                    System.out.println(out);
                }

                continue;
            }

            if ("cd".equals(cmd)) {
                if (parsed.size() < 2) {
                    continue;
                }
                String path = parsed.get(1);
                File newDir;
                if ("~".equals(path)) {
                    newDir = new File(System.getenv("HOME"));
                } else if (path.startsWith("/")) {
                    newDir = new File(path);
                } else {
                    newDir = new File(currentDirectory, path);
                }

                newDir = newDir.getCanonicalFile();
                if (newDir.exists() && newDir.isDirectory()) {
                    currentDirectory = newDir;
                } else {
                    System.out.println("cd: " + path + ": No such file or directory");
                }

                continue;
            }

            if ("type".equals(cmd)) {
                if (parsed.size() < 2) continue;
                String target = parsed.get(1);
               if ("echo".equals(target) ||
    "exit".equals(target) ||
    "type".equals(target) ||
    "pwd".equals(target) ||
    "cd".equals(target) ||
    "jobs".equals(target)) {
                    System.out.println(target + " is a shell builtin");
                } else {
                    String pathEnv = System.getenv("PATH");
                    if (pathEnv == null) pathEnv = "";
                    String[] paths = pathEnv.split(File.pathSeparator);
                    boolean found = false;
                    for (String p : paths) {
                        File f = new File(p, target);
                        if (f.exists() && f.canExecute()) {
                            System.out.println(target + " is " + f.getAbsolutePath());
                            found = true;
                            break;
                        }
                    }
                    if (!found) System.out.println(target + ": not found");
                }
                continue;
            }
          if ("jobs".equals(cmd)) {

    List<Job> toRemove = new ArrayList<>();

    int lastIndex = jobs.size() - 1;
    int previousIndex = jobs.size() - 2;

    for (int i = 0; i < jobs.size(); i++) {

        Job job = jobs.get(i);

        String marker = " ";

        if (i == lastIndex) {
            marker = "+";
        } else if (i == previousIndex) {
            marker = "-";
        }

        boolean finished = !job.process.isAlive();

if (!finished) {
    try {
        job.process.exitValue();
        finished = true;
    } catch (IllegalThreadStateException e) {
        finished = false;
    }
}

if (!finished) {

    System.out.printf(
        "[%d]%s %-24s %s%n",
        job.jobId,
        marker,
        "Running",
        job.command
    );

} else {

            String cmdText = job.command;
            if (cmdText.endsWith(" &")) {
                cmdText = cmdText.substring(0, cmdText.length() - 2);
            }

            System.out.printf(
                "[%d]%s %-24s %s%n",
                job.jobId,
                marker,
                "Done",
                cmdText
            );

            toRemove.add(job);
        }
    }

    jobs.removeAll(toRemove);

    continue;
          }
    

            // external commands
            String pathEnv = System.getenv("PATH");
            if (pathEnv == null) pathEnv = "";
            String[] paths = pathEnv.split(File.pathSeparator);
            File executable = null;
            for (String p : paths) {
                File f = new File(p, cmd);
                if (f.exists() && f.canExecute()) {
                    executable = f;
                    break;
                }
            }

            if (executable != null) {
                ProcessBuilder pb = new ProcessBuilder(parsed);
                pb.directory(currentDirectory);
                pb.environment().put("PATH", System.getenv("PATH"));

                File outFile = null;
                File errFile = null;
                if (redirectFile != null) {
                    outFile = resolveRedirectFile(currentDirectory, redirectFile);
                    ensureParentAndFileExists(outFile);
                    if (appendOut) {
                        pb.redirectOutput(ProcessBuilder.Redirect.appendTo(outFile));
                    } else {
                        pb.redirectOutput(ProcessBuilder.Redirect.to(outFile));
                    }
                }
                if (errorRedirectFile != null) {
                    errFile = resolveRedirectFile(currentDirectory, errorRedirectFile);
                    ensureParentAndFileExists(errFile);
                    if (appendErr) {
                        pb.redirectError(ProcessBuilder.Redirect.appendTo(errFile));
                    } else {
                        pb.redirectError(ProcessBuilder.Redirect.to(errFile));
                    }
                }

                final Process process;
                try {
                   process = pb.start();

                  
if (runInBackground) {

    int jobId = 1;

    while (true) {
        boolean used = false;

        for (Job j : jobs) {
            if (j.jobId == jobId) {
                used = true;
                break;
            }
        }

        if (!used) {
            break;
        }

        jobId++;
    }

    jobs.add(
        new Job(
            jobId,
            process,
            String.join(" ", parsed) + " &"
        )
    );

    System.out.println("[" + jobId + "] " + process.pid());

    if (redirectFile == null) {
        Thread bgOut = new Thread(() -> {
            try (Scanner s = new Scanner(process.getInputStream())) {
                while (s.hasNextLine()) {
                    System.out.println(s.nextLine());
                }
            }
        });
        bgOut.setDaemon(true);
        bgOut.start();
    }

    if (errorRedirectFile == null) {
        Thread bgErr = new Thread(() -> {
            try (Scanner s = new Scanner(process.getErrorStream())) {
                while (s.hasNextLine()) {
                    System.out.println(s.nextLine());
                }
            }
        });
        bgErr.setDaemon(true);
        bgErr.start();
    }

    continue;

    }

          }       catch (IOException e) {
                    System.out.println("Failed to start process: " + e.getMessage());
                    continue;
                }

                // Stream readers: start threads to consume streams when not redirected.
                Thread stdoutReader = null;
                Thread stderrReader = null;

                if (redirectFile == null) {
                    stdoutReader = new Thread(() -> {
                        try (Scanner s = new Scanner(process.getInputStream())) {
                            while (s.hasNextLine()) {
                                System.out.println(s.nextLine());
                            }
                        }
                    });
                    stdoutReader.setDaemon(true);
                    stdoutReader.start();
                }

                if (errorRedirectFile == null) {
                    stderrReader = new Thread(() -> {
                        try (Scanner s = new Scanner(process.getErrorStream())) {
                            while (s.hasNextLine()) {
                                // print stderr lines to stdout so tests capture them reliably
                                System.out.println(s.nextLine());
                            }
                        }
                    });
                    stderrReader.setDaemon(true);
                    stderrReader.start();
                }

                // Wait for process to finish, then join readers
                process.waitFor();

                if (stdoutReader != null) {
                    try {
                        stdoutReader.join();
                    } catch (InterruptedException ignored) {
                    }
                }
                if (stderrReader != null) {
                    try {
                        stderrReader.join();
                    } catch (InterruptedException ignored) {
                    }
                }
            } else {
                System.out.println(cmd + ": command not found");
            }
        }

        scanner.close();
    }
}