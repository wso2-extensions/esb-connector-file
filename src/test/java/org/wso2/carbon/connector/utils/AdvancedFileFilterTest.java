/*
 * Copyright (c) 2026, WSO2 LLC. (https://www.wso2.com).
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.wso2.carbon.connector.utils;

import org.wso2.org.apache.commons.vfs2.FileSystemException;
import org.wso2.org.apache.commons.vfs2.FileSystemManager;
import org.wso2.org.apache.commons.vfs2.impl.DefaultFileSystemManager;
import org.wso2.org.apache.commons.vfs2.provider.local.DefaultLocalFileProvider;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/**
 * Unit tests of the ant patterns of the advanced file filter (local file system).
 */
public class AdvancedFileFilterTest {

    private static FileSystemManager manager;
    private Path dir;

    private static synchronized FileSystemManager vfs() throws FileSystemException {
        if (manager == null) {
            DefaultFileSystemManager m = new DefaultFileSystemManager();
            m.addProvider("file", new DefaultLocalFileProvider());
            m.init();
            manager = m;
        }
        return manager;
    }

    @BeforeMethod
    public void setUp() throws IOException {
        dir = Files.createTempDirectory("advancedfilefilter-test");
    }

    @AfterMethod
    public void tearDown() throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }

    /** Writes a file with the given name to the test folder and tells whether the filter accepts it. */
    private boolean accepts(AdvancedFileFilter filter, String name) throws IOException {
        Path file = dir.resolve(name);
        Files.write(file, "data".getBytes(StandardCharsets.UTF_8));
        return filter.accepts(vfs().resolveFile(file.toUri().toString()));
    }

    @Test(description = "* matches any characters in the file name")
    public void starMatchesTheExtension() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "*.csv", null, null);
        Assert.assertTrue(accepts(filter, "data.csv"));
        Assert.assertFalse(accepts(filter, "data.txt"));
        Assert.assertFalse(accepts(filter, "data.csv.tmp"));
    }

    @Test(description = "? matches exactly one character")
    public void questionMarkMatchesOneCharacter() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "data?.csv", null, null);
        Assert.assertTrue(accepts(filter, "data1.csv"));
        Assert.assertFalse(accepts(filter, "data10.csv"));
        Assert.assertFalse(accepts(filter, "data.csv"));
    }

    @Test(description = "a comma separated list matches a file that matches any of the patterns")
    public void commaSeparatedPatternsMatchAnyOfThem() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "*.csv, *.txt", null, null);
        Assert.assertTrue(accepts(filter, "a.csv"));
        Assert.assertTrue(accepts(filter, "b.txt"));
        Assert.assertFalse(accepts(filter, "c.xml"));
    }

    @Test(description = "a dot is a literal dot, not any character")
    public void dotIsLiteral() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "a.csv", null, null);
        Assert.assertTrue(accepts(filter, "a.csv"));
        Assert.assertFalse(accepts(filter, "aXcsv"));
    }

    @Test(description = "regex characters in the pattern are matched literally")
    public void regexCharactersAreEscaped() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "report(1)+.csv", null, null);
        Assert.assertTrue(accepts(filter, "report(1)+.csv"));
        Assert.assertFalse(accepts(filter, "report11.csv"));
    }

    @Test(description = "** matches any characters, dots included")
    public void doubleStarMatchesAnyCharacters() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "**.csv", null, null);
        Assert.assertTrue(accepts(filter, "a.b.csv"));
        Assert.assertFalse(accepts(filter, "a.b.txt"));
    }

    @Test(description = "the exclude pattern is an ant pattern too and removes files the include pattern matches")
    public void excludePatternRemovesMatchingFiles() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", "*.csv", "temp*", null);
        Assert.assertTrue(accepts(filter, "report.csv"));
        Assert.assertFalse(accepts(filter, "temp.csv"));
    }

    @Test(description = "without an include pattern every file is accepted")
    public void noIncludePatternAcceptsEveryFile() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ant", null, null, null);
        Assert.assertTrue(accepts(filter, "anything.xml"));
    }

    @Test(description = "the filter type is not case sensitive")
    public void filterTypeIsCaseInsensitive() throws IOException {
        AdvancedFileFilter filter = new AdvancedFileFilter("ANT", "*.csv", null, null);
        Assert.assertTrue(accepts(filter, "x.csv"));
        Assert.assertFalse(accepts(filter, "x.txt"));
    }
}