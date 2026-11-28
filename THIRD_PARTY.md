# Third-party code

## Apache Harmony 5.0 class library (Apache License 2.0)

Source: https://archive.apache.org/dist/harmony/milestones/M12a/ (apache-harmony-5.0-src-r901653-snapshot.tar.gz, SHA-1 26db00cd0aa24215cde161958eac5666cc5c1abf), modules `luni`, `math`, `regex` and `concurrent` (`src/main/java`).

The files listed below are copied unmodified, and their Apache license headers are kept. The files under "Modified Harmony files" are adapted from Harmony and are listed separately.

- `java/io/BufferedInputStream.java`
- `java/io/BufferedOutputStream.java`
- `java/io/BufferedReader.java`
- `java/io/BufferedWriter.java`
- `java/io/ByteArrayInputStream.java`
- `java/io/ByteArrayOutputStream.java`
- `java/io/CharArrayReader.java`
- `java/io/CharArrayWriter.java`
- `java/io/DataInput.java`
- `java/io/DataInputStream.java`
- `java/io/DataOutput.java`
- `java/io/DataOutputStream.java`
- `java/io/EOFException.java`
- `java/io/FilterInputStream.java`
- `java/io/FilterOutputStream.java`
- `java/io/Flushable.java`
- `java/io/InputStream.java`
- `java/io/InterruptedIOException.java`
- `java/io/OutputStream.java`
- `java/io/PrintWriter.java`
- `java/io/PushbackInputStream.java`
- `java/io/Reader.java`
- `java/io/StringReader.java`
- `java/io/StringWriter.java`
- `java/io/UTFDataFormatException.java`
- `java/io/UnsupportedEncodingException.java`
- `java/io/Writer.java`
- `java/math/BigDecimal.java`
- `java/math/BigInteger.java`
- `java/math/BitLevel.java`
- `java/math/Conversion.java`
- `java/math/Division.java`
- `java/math/Elementary.java`
- `java/math/Logical.java`
- `java/math/MathContext.java`
- `java/math/Multiplication.java`
- `java/math/Primality.java`
- `java/math/RoundingMode.java`
- `java/net/MalformedURLException.java`
- `java/net/SocketTimeoutException.java`
- `java/net/URI.java`
- `java/net/URIEncoderDecoder.java`
- `java/net/URISyntaxException.java`
- `java/net/URL.java`
- `java/net/URLDecoder.java`
- `java/net/URLEncoder.java`
- `java/net/URLStreamHandler.java`
- `java/org/apache/harmony/luni/util/HistoricalNamesUtil.java`
- `java/org/apache/harmony/luni/util/PriviAction.java`
- `java/org/apache/harmony/luni/util/SneakyThrow.java`
- `java/org/apache/harmony/luni/util/URLUtil.java`
- `java/org/apache/harmony/luni/util/Util.java`
- `java/util/AbstractCollection.java`
- `java/util/AbstractList.java`
- `java/util/AbstractQueue.java`
- `java/util/AbstractSequentialList.java`
- `java/util/AbstractSet.java`
- `java/util/ArrayList.java`
- `java/util/BitSet.java`
- `java/util/Collections.java`
- `java/util/ConcurrentModificationException.java`
- `java/util/Dictionary.java`
- `java/util/EmptyStackException.java`
- `java/util/Enumeration.java`
- `java/util/HashMap.java`
- `java/util/HashSet.java`
- `java/util/Hashtable.java`
- `java/util/LinkedHashMap.java`
- `java/util/LinkedHashSet.java`
- `java/util/LinkedList.java`
- `java/util/ListIterator.java`
- `java/util/MapEntry.java`
- `java/util/NoSuchElementException.java`
- `java/util/Queue.java`
- `java/util/Random.java`
- `java/util/RandomAccess.java`
- `java/util/Set.java`
- `java/util/SortedMap.java`
- `java/util/SortedSet.java`
- `java/util/Stack.java`
- `java/util/StringTokenizer.java`
- `java/util/Vector.java`
- `java/util/regex/AbstractCharClass.java`
- `java/util/regex/AbstractLineTerminator.java`
- `java/util/regex/AbstractSet.java`
- `java/util/regex/AheadFSet.java`
- `java/util/regex/AltGroupQuantifierSet.java`
- `java/util/regex/AltQuantifierSet.java`
- `java/util/regex/AtomicFSet.java`
- `java/util/regex/AtomicJointSet.java`
- `java/util/regex/BackReferenceSet.java`
- `java/util/regex/BackReferencedSingleSet.java`
- `java/util/regex/BehindFSet.java`
- `java/util/regex/CIBackReferenceSet.java`
- `java/util/regex/CICharSet.java`
- `java/util/regex/CIDecomposedCharSet.java`
- `java/util/regex/CISequenceSet.java`
- `java/util/regex/CanClasses.java`
- `java/util/regex/CharClass.java`
- `java/util/regex/CharSet.java`
- `java/util/regex/CompositeGroupQuantifierSet.java`
- `java/util/regex/CompositeQuantifierSet.java`
- `java/util/regex/CompositeRangeSet.java`
- `java/util/regex/DecomposedCharSet.java`
- `java/util/regex/DotAllQuantifierSet.java`
- `java/util/regex/DotAllSet.java`
- `java/util/regex/DotQuantifierSet.java`
- `java/util/regex/DotSet.java`
- `java/util/regex/EOISet.java`
- `java/util/regex/EOLSet.java`
- `java/util/regex/EmptySet.java`
- `java/util/regex/FSet.java`
- `java/util/regex/FinalSet.java`
- `java/util/regex/GroupQuantifierSet.java`
- `java/util/regex/HangulDecomposedCharSet.java`
- `java/util/regex/HashDecompositions.java`
- `java/util/regex/HighSurrogateCharSet.java`
- `java/util/regex/I18n.java`
- `java/util/regex/IntArrHash.java`
- `java/util/regex/IntHash.java`
- `java/util/regex/JointSet.java`
- `java/util/regex/LeafQuantifierSet.java`
- `java/util/regex/LeafSet.java`
- `java/util/regex/Lexer.java`
- `java/util/regex/LowHighSurrogateRangeSet.java`
- `java/util/regex/LowSurrogateCharSet.java`
- `java/util/regex/MatchResult.java`
- `java/util/regex/MatchResultImpl.java`
- `java/util/regex/Matcher.java`
- `java/util/regex/MultiLineEOLSet.java`
- `java/util/regex/MultiLineSOLSet.java`
- `java/util/regex/NegativeLookAhead.java`
- `java/util/regex/NegativeLookBehind.java`
- `java/util/regex/NonCapFSet.java`
- `java/util/regex/NonCapJointSet.java`
- `java/util/regex/Pattern.java`
- `java/util/regex/PatternSyntaxException.java`
- `java/util/regex/PosAltGroupQuantifierSet.java`
- `java/util/regex/PosCompositeGroupQuantifierSet.java`
- `java/util/regex/PosPlusGroupQuantifierSet.java`
- `java/util/regex/PositiveLookAhead.java`
- `java/util/regex/PositiveLookBehind.java`
- `java/util/regex/PossessiveAltQuantifierSet.java`
- `java/util/regex/PossessiveCompositeQuantifierSet.java`
- `java/util/regex/PossessiveGroupQuantifierSet.java`
- `java/util/regex/PossessiveQuantifierSet.java`
- `java/util/regex/PreviousMatch.java`
- `java/util/regex/Quantifier.java`
- `java/util/regex/QuantifierSet.java`
- `java/util/regex/RangeSet.java`
- `java/util/regex/RelAltGroupQuantifierSet.java`
- `java/util/regex/RelCompositeGroupQuantifierSet.java`
- `java/util/regex/ReluctantAltQuantifierSet.java`
- `java/util/regex/ReluctantCompositeQuantifierSet.java`
- `java/util/regex/ReluctantGroupQuantifierSet.java`
- `java/util/regex/ReluctantQuantifierSet.java`
- `java/util/regex/SOLSet.java`
- `java/util/regex/SequenceSet.java`
- `java/util/regex/SingleDecompositions.java`
- `java/util/regex/SingleSet.java`
- `java/util/regex/SpecialToken.java`
- `java/util/regex/SupplCharSet.java`
- `java/util/regex/SupplRangeSet.java`
- `java/util/regex/UCIBackReferenceSet.java`
- `java/util/regex/UCICharSet.java`
- `java/util/regex/UCIDecomposedCharSet.java`
- `java/util/regex/UCIRangeSet.java`
- `java/util/regex/UCISequenceSet.java`
- `java/util/regex/UCISupplCharSet.java`
- `java/util/regex/UCISupplRangeSet.java`
- `java/util/regex/UEOLSet.java`
- `java/util/regex/UMultiLineEOLSet.java`
- `java/util/regex/UnicodeCategory.java`
- `java/util/regex/UnicodeCategoryScope.java`
- `java/util/regex/UnifiedQuantifierSet.java`
- `java/util/regex/WordBoundary.java`

### Modified Harmony files

These files come from Harmony, with local changes. `Closeable` extends the Java 7 `AutoCloseable`. `Arrays` gets the Java 6 `copyOf` and `copyOfRange`
overloads, which Harmony 5.0 lacks. The message lookup (`Messages`, `Msg`) returns the message keys
instead of loading the Harmony resource bundles, and the protocol handlers (`http`, `https`, `file`) only
parse URLs: connections are not implemented, and unused Harmony dependencies are removed. The Apache
header is removed from the message and handler files.

- `java/org/apache/harmony/luni/util/Msg.java`
- `java/org/apache/harmony/luni/internal/nls/Messages.java`
- `java/org/apache/harmony/math/internal/nls/Messages.java`
- `java/org/apache/harmony/regex/internal/nls/Messages.java`
- `java/org/apache/harmony/luni/internal/net/www/protocol/http/Handler.java`
- `java/org/apache/harmony/luni/internal/net/www/protocol/https/Handler.java`
- `java/org/apache/harmony/luni/internal/net/www/protocol/file/Handler.java`
- `java/io/Closeable.java`
- `java/util/AbstractMap.java` (adds the Java 6 `AbstractMap.SimpleEntry` and `SimpleImmutableEntry`)
- `java/util/TreeMap.java` and `java/util/TreeSet.java` (implement `NavigableMap` and `NavigableSet`; the navigation methods are defaults of those interfaces, which are our own code)
- `java/util/Arrays.java`

### Own code with Harmony names

Some files in `lib/java` have the same name as a Harmony class but are our own Java 8 rewrites (for
example `Map`, `List`, `Iterator`, `Comparator`, `Integer`, `Locale`, the `java.nio` buffers and the
`java.io` file classes). They are not derived from Harmony and are not listed above. They are covered by
the Apache License 2.0 of this repository (see LICENSE).

## ThreeTen-Backport 1.7.5 (BSD-3-Clause)

Source: https://repo1.maven.org/maven2/org/threeten/threetenbp/1.7.5/ (threetenbp-1.7.5-sources.jar, SHA-1 verified; the TZDB.dat data is from threetenbp-1.7.5.jar). The license text is in `licenses/threetenbp-BSD-3-Clause.txt`.

The packages are renamed from `org.threeten.bp` to `java.time` (sub-packages as in the JDK), to provide the Java 8 `java.time` API. `org.threeten.bp.jdk8` keeps its name. The copyright headers are kept. Changes: packages renamed; `ZoneRulesInitializer` registers the TZDB provider directly instead of using ServiceLoader; `TzdbZoneRulesProvider` reads the zone data through `TzdbInputStream` (native `TzdbData.size`/`read`) instead of class-path resources; `NavigableMap`/`ConcurrentSkipListMap` replaced by `SortedMap`/`TreeMap` (single-threaded VM); `TzdbZoneRulesCompiler` removed (build tool); Java 6 helpers in `Jdk8Methods` (`copyOf`, `copyOfRange`, `Entry`). The zone data is read in place from flash (`TzdbInputStream`, `TzdbRuleRef`, native `TzdbData`), and rule blobs are read on first use.

- `java/org/threeten/bp/jdk8/DefaultInterfaceEra.java`
- `java/org/threeten/bp/jdk8/DefaultInterfaceTemporal.java`
- `java/org/threeten/bp/jdk8/DefaultInterfaceTemporalAccessor.java`
- `java/org/threeten/bp/jdk8/Jdk8Methods.java`
- `java/time/Clock.java`
- `java/time/DateTimeException.java`
- `java/time/DateTimeUtils.java`
- `java/time/DayOfWeek.java`
- `java/time/Duration.java`
- `java/time/Instant.java`
- `java/time/LocalDate.java`
- `java/time/LocalDateTime.java`
- `java/time/LocalTime.java`
- `java/time/Month.java`
- `java/time/MonthDay.java`
- `java/time/OffsetDateTime.java`
- `java/time/OffsetTime.java`
- `java/time/Period.java`
- `java/time/Ser.java`
- `java/time/Year.java`
- `java/time/YearMonth.java`
- `java/time/ZoneId.java`
- `java/time/ZoneOffset.java`
- `java/time/ZoneRegion.java`
- `java/time/ZonedDateTime.java`
- `java/time/chrono/AbstractChronology.java`
- `java/time/chrono/ChronoDateImpl.java`
- `java/time/chrono/ChronoLocalDate.java`
- `java/time/chrono/ChronoLocalDateTime.java`
- `java/time/chrono/ChronoLocalDateTimeImpl.java`
- `java/time/chrono/ChronoPeriod.java`
- `java/time/chrono/ChronoPeriodImpl.java`
- `java/time/chrono/ChronoZonedDateTime.java`
- `java/time/chrono/ChronoZonedDateTimeImpl.java`
- `java/time/chrono/Chronology.java`
- `java/time/chrono/Era.java`
- `java/time/chrono/HijrahChronology.java`
- `java/time/chrono/HijrahDate.java`
- `java/time/chrono/HijrahEra.java`
- `java/time/chrono/IsoChronology.java`
- `java/time/chrono/IsoEra.java`
- `java/time/chrono/JapaneseChronology.java`
- `java/time/chrono/JapaneseDate.java`
- `java/time/chrono/JapaneseEra.java`
- `java/time/chrono/MinguoChronology.java`
- `java/time/chrono/MinguoDate.java`
- `java/time/chrono/MinguoEra.java`
- `java/time/chrono/Ser.java`
- `java/time/chrono/ThaiBuddhistChronology.java`
- `java/time/chrono/ThaiBuddhistDate.java`
- `java/time/chrono/ThaiBuddhistEra.java`
- `java/time/format/DateTimeBuilder.java`
- `java/time/format/DateTimeFormatStyleProvider.java`
- `java/time/format/DateTimeFormatter.java`
- `java/time/format/DateTimeFormatterBuilder.java`
- `java/time/format/DateTimeParseContext.java`
- `java/time/format/DateTimeParseException.java`
- `java/time/format/DateTimePrintContext.java`
- `java/time/format/DateTimeTextProvider.java`
- `java/time/format/DecimalStyle.java`
- `java/time/format/FormatStyle.java`
- `java/time/format/ResolverStyle.java`
- `java/time/format/SignStyle.java`
- `java/time/format/SimpleDateTimeFormatStyleProvider.java`
- `java/time/format/SimpleDateTimeTextProvider.java`
- `java/time/format/TextStyle.java`
- `java/time/temporal/ChronoField.java`
- `java/time/temporal/ChronoUnit.java`
- `java/time/temporal/IsoFields.java`
- `java/time/temporal/JulianFields.java`
- `java/time/temporal/Temporal.java`
- `java/time/temporal/TemporalAccessor.java`
- `java/time/temporal/TemporalAdjuster.java`
- `java/time/temporal/TemporalAdjusters.java`
- `java/time/temporal/TemporalAmount.java`
- `java/time/temporal/TemporalField.java`
- `java/time/temporal/TemporalQueries.java`
- `java/time/temporal/TemporalQuery.java`
- `java/time/temporal/TemporalUnit.java`
- `java/time/temporal/UnsupportedTemporalTypeException.java`
- `java/time/temporal/ValueRange.java`
- `java/time/temporal/WeekFields.java`
- `java/time/zone/Ser.java`
- `java/time/zone/StandardZoneRules.java`
- `java/time/zone/TzdbData.java`
- `java/time/zone/TzdbZoneRulesProvider.java`
- `java/time/zone/ZoneOffsetTransition.java`
- `java/time/zone/ZoneOffsetTransitionRule.java`
- `java/time/zone/ZoneRules.java`
- `java/time/zone/ZoneRulesBuilder.java`
- `java/time/zone/ZoneRulesException.java`
- `java/time/zone/ZoneRulesInitializer.java`
- `java/time/zone/ZoneRulesProvider.java`

## TinyTLS 0.2.0 (Apache License 2.0)

Source: https://github.com/pschatzmann/TinyTLS (the Arduino library, version 0.2.0). The headers
are copied into `src/tinyjvm/tls/` (`TinyTLS.h` and `tinytls/`), with the license in
`src/tinyjvm/tls/LICENSE.TinyTLS`. TinyTLS is a header-only TLS 1.3 client.

Changes for TinyJVM (the rest is unmodified):

- `tls/tinytls/config.h`: the trust-store and MPI capacity constants (`TINYTLS_X509_MAX_CERTS`,
  `TINYTLS_X509_MAX_CERT_SIZE`, `TINYTLS_X509_MAX_CHAIN`, `TINYTLS_MPI_MAX_LIMBS`) are wrapped in
  `#ifndef`, so the build can set them. `src/tinyjvm/Tls.h` sets larger values for the system CA bundle.
- `tls/tinytls/x509.h`: `CertificateStore::addPem` skips a root certificate that uses an algorithm TinyTLS
  does not implement, instead of failing the whole bundle. Malformed input still fails.

## Files of TinyJVM (Apache License 2.0)

TinyJVM's own files, including replacements for Harmony's helpers and the Java 8 APIs:

- replacement helpers: `org/apache/harmony/**/nls/Messages.java`, `org/apache/harmony/luni/util/Msg.java` (return message keys instead of localized text)
- serialization stubs (`ObjectInputStream`, `ObjectOutputStream`, `ObjectStreamField`, `ObjectInput`, `ObjectOutput`, `Externalizable`): serialization is not supported; every operation throws IOException
- `java.net` sockets (`Socket`, `ServerSocket`, `InetAddress`, `NetworkSystem`), protocol handlers for http/https/file (URL parsing only)
- `java.nio` minimal slice (`ByteBuffer`, `CharBuffer`, `Charset`), `java.text.ParsePosition`
- `java.util` Java 8 interfaces (`Map`, `Collection`, `Iterator`, `List`, `Comparator`, `Iterable`, `java.util.function.*`), `Objects`, `Locale`, `ResourceBundle`, `ListResourceBundle`, `StringTokenizer`-free helpers
- single-threaded `java.util.concurrent` classes (`ConcurrentHashMap`, `ConcurrentMap`, `CopyOnWriteArraySet`, `CopyOnWriteArrayList`, `atomic.*`)
- `java.lang`: wrappers and helpers (`Integer`, `Long`, `Boolean`, `Character` (Unicode-aware subset), `Number`, `Cloneable`, `Appendable`, `Primitives`, `StringBuffer`), `java.lang.reflect.Array` native
- `tools/` and `lib/java/time/zone/TzdbData.java` (native declaration)
