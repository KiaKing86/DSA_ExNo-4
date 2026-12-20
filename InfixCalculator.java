import java.util.*;

public class InfixCalculator {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Infix / Postfix / Prefix Calculator ===");
        System.out.println("Supported operators: +  -  *  /  ^  and parentheses ( )");
        System.out.println("Type 'exit' to quit.\n");

        while (true) {
            System.out.print("Enter infix expression: ");
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("exit")) {
                System.out.println("Exiting...");
                break;
            }

            if (input.isEmpty()) {
                continue;
            }

            try {
                List<String> tokens = tokenize(input);
                List<String> postfix = infixToPostfix(tokens, false);
                List<String> prefix = infixToPrefix(tokens);

                System.out.println("----------------------------------------");
                System.out.println("Postfix: " + String.join(" ", postfix));
                System.out.println("Prefix:  " + String.join(" ", prefix));

                if (isNumericExpression(tokens)) {
                    double result = evaluatePostfix(postfix);
                    System.out.println("Type: Numeric");
                    if (result == Math.floor(result) && !Double.isInfinite(result)) {
                        System.out.println("Result: " + (long) result);
                    } else {
                        System.out.println("Result: " + result);
                    }
                } else {
                    System.out.println("Type: Symbolic (Conversion only)");
                }
                System.out.println("----------------------------------------\n");

            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage() + "\n");
            }
        }

        scanner.close();
    }

    private static List<String> tokenize(String expr) {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        int n = expr.length();

        while (i < n) {
            char c = expr.charAt(i);

            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }

            boolean isUnaryMinus = (c == '-')
                    && (tokens.isEmpty() || tokens.get(tokens.size() - 1).equals("(")
                    || isOperator(tokens.get(tokens.size() - 1)))
                    && (i + 1 < n && (Character.isDigit(expr.charAt(i + 1)) || expr.charAt(i + 1) == '.'));

            if (Character.isDigit(c) || c == '.' || isUnaryMinus) {
                StringBuilder num = new StringBuilder();
                if (isUnaryMinus) {
                    num.append(c);
                    i++;
                }
                boolean hasDot = false;
                while (i < n && (Character.isDigit(expr.charAt(i)) || expr.charAt(i) == '.')) {
                    if (expr.charAt(i) == '.') {
                        if (hasDot) {
                            throw new IllegalArgumentException("Invalid decimal number.");
                        }
                        hasDot = true;
                    }
                    num.append(expr.charAt(i));
                    i++;
                }
                tokens.add(num.toString());
            } else if (Character.isLetter(c) || c == '_') {
                StringBuilder var = new StringBuilder();
                while (i < n && (Character.isLetterOrDigit(expr.charAt(i)) || expr.charAt(i) == '_')) {
                    var.append(expr.charAt(i));
                    i++;
                }
                tokens.add(var.toString());
            } else if (isOperator(String.valueOf(c)) || c == '(' || c == ')') {
                tokens.add(String.valueOf(c));
                i++;
            } else {
                throw new IllegalArgumentException("Invalid character: " + c);
            }
        }

        return tokens;
    }

    private static List<String> infixToPostfix(List<String> tokens, boolean forPrefix) {
        List<String> output = new ArrayList<>();
        Stack<String> stack = new Stack<>();

        for (String token : tokens) {
            if (isOperand(token)) {
                output.add(token);
            } else if (token.equals("(")) {
                stack.push(token);
            } else if (token.equals(")")) {
                while (!stack.isEmpty() && !stack.peek().equals("(")) {
                    output.add(stack.pop());
                }
                if (stack.isEmpty() || !stack.peek().equals("(")) {
                    throw new IllegalArgumentException("Mismatched parentheses.");
                }
                stack.pop();
            } else if (isOperator(token)) {
                while (!stack.isEmpty() && isOperator(stack.peek()) && shouldPop(stack.peek(), token, forPrefix)) {
                    output.add(stack.pop());
                }
                stack.push(token);
            }
        }

        while (!stack.isEmpty()) {
            String top = stack.pop();
            if (top.equals("(") || top.equals(")")) {
                throw new IllegalArgumentException("Mismatched parentheses.");
            }
            output.add(top);
        }

        return output;
    }

    private static List<String> infixToPrefix(List<String> tokens) {
        List<String> reversed = new ArrayList<>();
        for (int i = tokens.size() - 1; i >= 0; i--) {
            String token = tokens.get(i);
            if (token.equals("(")) {
                reversed.add(")");
            } else if (token.equals(")")) {
                reversed.add("(");
            } else {
                reversed.add(token);
            }
        }

        List<String> postfixOfReversed = infixToPostfix(reversed, true);
        Collections.reverse(postfixOfReversed);
        return postfixOfReversed;
    }

    private static double evaluatePostfix(List<String> postfix) {
        Stack<Double> stack = new Stack<>();

        for (String token : postfix) {
            if (isNumber(token)) {
                stack.push(Double.parseDouble(token));
            } else if (isOperator(token)) {
                if (stack.size() < 2) {
                    throw new IllegalArgumentException("Invalid expression structure.");
                }
                double b = stack.pop();
                double a = stack.pop();
                double res = applyOperator(a, b, token);
                stack.push(res);
            }
        }

        if (stack.size() != 1) {
            throw new IllegalArgumentException("Invalid expression structure.");
        }

        return stack.pop();
    }

    private static double applyOperator(double a, double b, String op) {
        switch (op) {
            case "+": return a + b;
            case "-": return a - b;
            case "*": return a * b;
            case "/":
                if (b == 0) {
                    throw new ArithmeticException("Division by zero is not allowed.");
                }
                return a / b;
            case "^": return Math.pow(a, b);
            default:
                throw new IllegalArgumentException("Unknown operator: " + op);
        }
    }

    private static boolean shouldPop(String stackTop, String current, boolean forPrefix) {
        int topPrec = precedence(stackTop);
        int currPrec = precedence(current);

        if (forPrefix) {
            return isRightAssociative(current) ? topPrec >= currPrec : topPrec > currPrec;
        } else {
            return isRightAssociative(current) ? topPrec > currPrec : topPrec >= currPrec;
        }
    }

    private static int precedence(String op) {
        switch (op) {
            case "+":
            case "-":
                return 1;
            case "*":
            case "/":
                return 2;
            case "^":
                return 3;
            default:
                return 0;
        }
    }

    private static boolean isRightAssociative(String op) {
        return op.equals("^");
    }

    private static boolean isOperator(String token) {
        return token.equals("+") || token.equals("-") || token.equals("*")
                || token.equals("/") || token.equals("^");
    }

    private static boolean isOperand(String token) {
        return !isOperator(token) && !token.equals("(") && !token.equals(")");
    }

    private static boolean isNumber(String token) {
        return token.matches("-?(\\d+(\\.\\d*)?|\\.\\d+)");
    }

    private static boolean isNumericExpression(List<String> tokens) {
        boolean hasOperand = false;
        for (String token : tokens) {
            if (isOperand(token)) {
                hasOperand = true;
                if (!isNumber(token)) {
                    return false;
                }
            }
        }
        return hasOperand;
    }
}
