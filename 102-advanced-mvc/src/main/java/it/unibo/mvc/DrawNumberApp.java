package it.unibo.mvc;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Application entry point for DrawNumber game.
 */
public final class DrawNumberApp implements DrawNumberViewObserver {
    /*
    private static int MIN = 0;
    private static int MAX = 100;
    private static int ATTEMPTS = 10;
    //these three are not required, the builder pattern for Configuration is more efficent
    */
    private static final String CONFIG_STRING = "config.yml";

    private final DrawNumber model;
    private final List<DrawNumberView> views;

    /**
     * Constructor.
     *
     * @param views
     *            the views to attach
     */
    public DrawNumberApp(final DrawNumberView... views) {
        /*Side-effect proof*/
        this.views = Arrays.asList(Arrays.copyOf(views, views.length));
        for (final DrawNumberView view: views) {
            view.setObserver(this);
            view.start();
        }

        final Configuration.Builder configurationBuilder = new Configuration.Builder();
        //reading all lines from config files and making a configuration with builder pattern
        try (final BufferedReader config = new BufferedReader(
                new InputStreamReader( 
                    Objects.requireNonNull(ClassLoader.getSystemResourceAsStream(CONFIG_STRING) ) 
                )
            )
        ) {
            for(var contents = config.readLine(); contents != null; contents = config.readLine()) {
                final String[] s = contents.split(":");
                final int value = Integer.parseInt(s[1].trim());
                switch (s[0].trim()) {
                    case "max":
                        configurationBuilder.withMax(value);
                        break;
                    
                    case "min":
                        configurationBuilder.withMin(value);
                        break;

                    case "attempts":
                        configurationBuilder.withAttempts(value);
                    default:
                        break;
                }
            }
        } catch (IOException | NumberFormatException e) {
            //TODO make a method that displays an error on view
            e.printStackTrace();
        } catch (NullPointerException n) {
            //i should make a default configuration here
            throw new NullPointerException("error reading file! is "+CONFIG_STRING+" the correct file?");
        }
        final Configuration configuration = configurationBuilder.build();

        this.model = configuration.isConsistent()
        ? new DrawNumberImpl(configuration)
        : new DrawNumberImpl(new Configuration.Builder().build());
    }

    private void displayError(final String err) {
        for (final DrawNumberView view: views) {
            view.displayError(err);
        }
    }

    @Override
    public void newAttempt(final int n) {
        try {
            final DrawResult result = model.attempt(n);
            for (final DrawNumberView view: views) {
                view.result(result);
            }
        } catch (final IllegalArgumentException e) {
            for (final DrawNumberView view: views) {
                view.numberIncorrect();
            }
        }
    }

    @Override
    public void resetGame() {
        this.model.reset();
    }

    @Override
    @SuppressFBWarnings(
        value = "DM_EXIT",
        justification = "Acceptable for exercising purposes."
    )
    public void quit() {
        /*
         * A bit harsh. A good application should configure the graphics to exit by
         * natural termination when closing is hit. To do things more cleanly, attention
         * should be paid to alive threads, as the application would continue to persist
         * until the last thread terminates.
         */
        System.exit(0);
    }

    /**
     * Application entry point.
     *
     * @throws FileNotFoundException if the configuration file cannot be fetched
     */
    public static void main() throws FileNotFoundException {
        new DrawNumberApp(new DrawNumberViewImpl(),
            new DrawNumberViewImpl(),
            new PrintStreamView(System.out),
            new PrintStreamView("output.log")
        );
        //TODO: all views play the same game. Is this intended, or should each view have it's own game/model?
    }

}
