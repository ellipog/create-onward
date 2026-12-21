package com.zurrtum.create.foundation.utility;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.zurrtum.create.catnip.data.Glob;

import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Compiled patterns of the addresses and station names that filters use
 */
public class GlobCache {
    private static final LoadingCache<String, Predicate<String>> CACHE = CacheBuilder.newBuilder()
        .expireAfterAccess(15, TimeUnit.MINUTES).maximumSize(2048)
        .build(CacheLoader.from(glob -> Pattern.compile(Glob.toRegexPattern(glob, "")).asMatchPredicate()));

    public static Predicate<String> get(String glob) {
        return CACHE.getUnchecked(glob);
    }
}
