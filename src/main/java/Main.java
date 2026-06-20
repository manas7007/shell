import java.util.Scanner;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Paths;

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
            String redirectFile = null;

for (int i = 0; i < parsed.size(); i++) {

    if (parsed.get(i).equals(">") ||
        parsed.get(i).equals("1>")) {

        if (i + 1 < parsed.size()) {
            redirectFile = parsed.get(i + 1);
        }

        parsed = new ArrayList<>(parsed.subList(0, i));
        break;
    }
}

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

    String out = output.toString();

    if (redirectFile != null) {

        Files.writeString(
                Paths.get(redirectFile),
                out + "\n");

    } else {

        System.out.println(out);
    }
}

            // pwd
            else if (cmd.equals("pwd")) {

    String out =
            currentDirectory.getCanonicalPath();

    if (redirectFile != null) {

        Files.writeString(
                Paths.get(redirectFile),
                out + "\n");

    } else {

        System.out.println(out);
    }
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

        if (redirectFile != null) {

            pb.redirectOutput(
                    ProcessBuilder.Redirect.to(
                            new File(redirectFile)));

            pb.redirectError(
                    ProcessBuilder.Redirect.INHERIT);
        }

        Process process = pb.start();

        if (redirectFile == null) {

            Scanner stdout =
                    new Scanner(
                            process.getInputStream());

            while (stdout.hasNextLine()) {

                System.out.println(
                        stdout.nextLine());
            }

            stdout.close();
        }

        process.waitFor();

    } else {

        System.out.println(
                command + ": command not found");
    }
}
            
        }

        scanner.close();
    }
}