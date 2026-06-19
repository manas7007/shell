import java.util.Scanner;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Main {

    private static List<String> parseCommand(String input) {

        List<String> tokens = new ArrayList<>();

        StringBuilder current = new StringBuilder();

        boolean inSingleQuotes = false;

        for (int i = 0; i < input.length(); i++) {

            char c = input.charAt(i);

            if (c == '\'') {
                inSingleQuotes = !inSingleQuotes;
                continue;
            }

            if (Character.isWhitespace(c) && !inSingleQuotes) {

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

            // exit
            if (command.equals("exit")) {
                break;
            }

            // echo
            else if (command.startsWith("echo ")) {

                List<String> parts = parseCommand(command);

                StringBuilder output = new StringBuilder();

                for (int i = 1; i < parts.size(); i++) {

                    if (i > 1) {
                        output.append(" ");
                    }

                    output.append(parts.get(i));
                }

                System.out.println(output);
            }

            // pwd
            else if (command.equals("pwd")) {

                System.out.println(
                        currentDirectory.getCanonicalPath());
            }

            // cd
            else if (command.startsWith("cd ")) {

                String path = command.substring(3);

                File newDir;

                if (path.equals("~")) {

                    String home = System.getenv("HOME");
                    newDir = new File(home);

                } else if (path.startsWith("/")) {

                    newDir = new File(path);

                } else {

                    newDir = new File(currentDirectory, path);
                }

                newDir = newDir.getCanonicalFile();

                if (newDir.exists() && newDir.isDirectory()) {

                    currentDirectory = newDir;

                } else {

                    System.out.println(
                            "cd: "
                                    + path
                                    + ": No such file or directory");
                }
            }

            // type
            else if (command.startsWith("type ")) {

                String cmd = command.substring(5);

                if (cmd.equals("echo")
                        || cmd.equals("exit")
                        || cmd.equals("type")
                        || cmd.equals("pwd")
                        || cmd.equals("cd")) {

                    System.out.println(
                            cmd + " is a shell builtin");

                } else {

                    String pathEnv = System.getenv("PATH");

                    String[] paths =
                            pathEnv.split(File.pathSeparator);

                    boolean found = false;

                    for (String path : paths) {

                        File file = new File(path, cmd);

                        if (file.exists()
                                && file.canExecute()) {

                            System.out.println(
                                    cmd
                                            + " is "
                                            + file.getAbsolutePath());

                            found = true;
                            break;
                        }
                    }

                    if (!found) {

                        System.out.println(
                                cmd + ": not found");
                    }
                }
            }

            // external commands
            else {

                List<String> parts = parseCommand(command);

                if (parts.isEmpty()) {
                    continue;
                }

                String cmd = parts.get(0);

                String pathEnv = System.getenv("PATH");

                String[] paths =
                        pathEnv.split(File.pathSeparator);

                File executable = null;

                for (String path : paths) {

                    File file = new File(path, cmd);

                    if (file.exists()
                            && file.canExecute()) {

                        executable = file;
                        break;
                    }
                }

                if (executable != null) {

                    List<String> processArgs =
                            new ArrayList<>();

                    processArgs.add(cmd);

                    for (int i = 1;
                         i < parts.size();
                         i++) {

                        processArgs.add(parts.get(i));
                    }

                    ProcessBuilder pb =
                            new ProcessBuilder(processArgs);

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