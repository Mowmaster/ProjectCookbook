package com.mowmaster.projectcookbook.Brewing;

/**
 * A clay jar: a fermenting jar (the same brewing, FermentingJarBlockEntity) made of clay, so it can't be seen into.
 * Wine fermented in it comes out a little rougher; but sealed with a clay ball over a finished wine it rests it
 * (Ageing: up to 12 days count), which a glass jar can't. Empty-handed opens it again.
 */
public class ClayJarBlock extends FermentingJarBlock {
    public ClayJarBlock(Properties properties) {
        super(properties);
    }
}
