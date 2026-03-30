package com.ecommerce;

import com.ecommerce.cli.CLIMenu;

public class Main {
    public static void main(String[] args) {
        AppContext ctx = new AppContext();
        CLIMenu menu = new CLIMenu(ctx);
        menu.run();
    }
}
