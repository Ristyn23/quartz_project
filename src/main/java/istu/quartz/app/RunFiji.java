package istu.quartz.app;

import net.imagej.ImageJ;

public class RunFiji {
    public static void main(String[] args) {
        ImageJ ij = new ImageJ();
        ij.ui().showUI();
        ij.command().run(istu.quartz.commands.AnalyzeQuartzCommand.class, true);
    }
}