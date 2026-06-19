import java.util.Scanner;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Main {

  
      private static List<String> parseCommand(String input) {

    List<String> tokens = new ArrayList<>();
    StringBuilder current = new StringBuilder();

    boolean inSingleQuotes = false;
    boolean inDoubleQuotes = false;

    for (int i = 0; i < input.length(); i++) {

        char c = input.charAt(i);

        // Single quotes
        if (c == '\'' && !inDoubleQuotes) {
            inSingleQuotes = !inSingleQuotes;
            continue;
        }

        // Double quotes
        if (c == '"' && !inSingleQuotes) {
            inDoubleQuotes = !inDoubleQuotes;
            continue;
        }

        // Backslashes inside single quotes are literal
        if (c == '\\' && inSingleQuotes) {
            current.append('\\');
            continue;
        }

        // Backslashes inside double quotes
        if (c == '\\' && inDoubleQuotes) {

            if (i + 1 < input.length()) {

                char next = input.charAt(i + 1);

                // \" -> "
                if (next == '"') {
                    current.append('"');
                    i++;
                    continue;
                }

                // \\ -> \
                if (next == '\\') {
                    current.append('\\');
                    i++;
                    continue;
                }

                // For all other characters, keep the backslash
                current.append('\\');
                continue;
            }

            current.append('\\');
            continue;
        }

        // Backslashes outside quotes
        if (c == '\\' && !inSingleQuotes && !inDoubleQuotes) {

            if (i + 1 < input.length()) {
                current.append(input.charAt(i + 1));
                i++;
            }

            continue;
        }

        // Split on whitespace outside quotes
        if (Character.isWhitespace(c)
                && !inSingleQuotes
                && !inDoubleQuotes) {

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

    public static void main(String[] args) throws Exception {

        Scanner scanner = new Scanner(System.in);

        File currentDirectory =
                new File(System.getProperty("user.dir"));

        while (true) {

            System.out.print("$ ");

            String command = scanner.nextLine();

            if (command.isEmpty()) {
                continue;
            }

            List<String> parsed = parseCommand(command);

            if (parsed.isEmpty()) {
                continue;
            }

            String cmd = parsed.get(0);

            // exit
            if (cmd.equals("exit")) {
                break;
            }

            // echo
            else if (cmd.equals("echo")) {

                StringBuilder output = new StringBuilder();

                for (int i = 1; i < parsed.size(); i++) {

                    if (i > 1) {
                        output.append(" ");
                    }

                    output.append(parsed.get(i));
                }

                System.out.println(output);
            }

            // pwd
            else if (cmd.equals("pwd")) {

                System.out.println(
                        currentDirectory.getCanonicalPath());
            }

            // cd
            else if (cmd.equals("cd")) {

                if (parsed.size() < 2) {
                    continue;
                }

                String path = parsed.get(1);

                File newDir;

                if (path.equals("~")) {

                    newDir =
                            new File(System.getenv("HOME"));

                } else if (path.startsWith("/")) {

                    newDir = new File(path);

                } else {

                    newDir =
                            new File(currentDirectory, path);
                }

                newDir = newDir.getCanonicalFile();

                if (newDir.exists()
                        && newDir.isDirectory()) {

                    currentDirectory = newDir;

                } else {

                    System.out.println(
                            "cd: " + path
                                    + ": No such file or directory");
                }
            }

            // type
            else if (cmd.equals("type")) {

                if (parsed.size() < 2) {
                    continue;
                }

                String target = parsed.get(1);

                if (target.equals("echo")
                        || target.equals("exit")
                        || target.equals("type")
                        || target.equals("pwd")
                        || target.equals("cd")) {

                    System.out.println(
                            target + " is a shell builtin");

                } else {

                    String[] paths =
                            System.getenv("PATH")
                                    .split(File.pathSeparator);

                    boolean found = false;

                    for (String path : paths) {

                        File file =
                                new File(path, target);

                        if (file.exists()
                                && file.canExecute()) {

                            System.out.println(
                                    target + " is "
                                            + file.getAbsolutePath());

                            found = true;
                            break;
                        }
                    }

                    if (!found) {
                        System.out.println(
                                target + ": not found");
                    }
                }
            }

            // external commands
            else {

                String[] paths =
                        System.getenv("PATH")
                                .split(File.pathSeparator);

                File executable = null;

                for (String path : paths) {

                    File file =
                            new File(path, cmd);

                    if (file.exists()
                            && file.canExecute()) {

                        executable = file;
                        break;
                    }
                }

                if (executable != null) {

                    ProcessBuilder pb =
                            new ProcessBuilder(parsed);

                    pb.directory(currentDirectory);

                    pb.environment().put(
                            "PATH",
                            System.getenv("PATH"));

                    pb.redirectErrorStream(true);

                    Process process = pb.start();

                    Scanner processOutput =
                            new Scanner(
                                    process.getInputStream());

                    while (processOutput.hasNextLine()) {

                        System.out.println(
                                processOutput.nextLine());
                    }

                    process.waitFor();
                    processOutput.close();

                } else {

                    System.out.println(
                            command + ": command not found");
                }
            }
        }

        scanner.close();
    }
}