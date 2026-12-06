# Bundled packwiz tools: scoped notices and source availability

Bootstrap 0.0.3 and installer 0.5.14 are bundled unchanged. Their own-code MIT
notices do not relicense dependencies. This bundle preserves the existing embedded
notices and adds the identified missing dependency notices. No tools were rebuilt.

The original bootstrap carries Commons CLI 1.4 and minimal-json 0.9.5.
The installer carries CLI 1.5.0, Gson, Okio, OkHttp, Kotlin and 4koma/ANTLR.
Keep the bootstrap CLI notice and the installer's separate CLI 1.5.0 notice.
ANTLR's full root license retains a separately scoped JavaScript MIT section;
this is not a claim that the installer contains JavaScript.

The shaded kotlin/reflect/jvm/internal/impl/protobuf/ runtime is attributed to
Protocol Buffers 2.6.1, Copyright 2008 Google Inc., BSD-3-Clause. The selected
Kotlin 1.7.10 source declares 2.6.1, relocates com.google.protobuf to
org.jetbrains.kotlin.protobuf, keeps the lite runtime and embeds/relocates that
runtime under kotlin.reflect.jvm.internal.impl. This identifies notice scope,
not a reproducible build or byte-equivalence proof of the tool binary.

Kotlin own code is Apache-2.0 (JetBrains and contributors). Its retained
kotlin.reflect.jvm.internal.pcollections classes have the separate Harold Cooper
MIT notice. Kotlin's upstream inventory also attributes applicable derived
collection/unsigned routines to GWT (Google Inc., 2007-08) and Guava (The Guava
Authors, 2011), Apache-2.0; scoped copies are supplied. The Boost math license is
retained as an additional scoped Kotlin math notice (Eric Ford / Hubert Holin,
2001); it does not assert that Kotlin compiler, JS or test-data code is bundled.
No Kotlin-wide blanket permission is substituted for these specific grants.

OkHttp publicsuffixes.gz contains MPL-2.0 data. The matched readable source is
provided in source/public_suffix_list.dat with the MPL text and original NOTICE.
All 8,845 ordinary rules and eight exceptions were previously compared; this is
rule correspondence, not a reproduction of compressed bytes or the installer.
Recipients may obtain and modify that supplied readable source under MPL-2.0.
No list changes were made; do not run an upstream current-list fetch and call it
a reconstruction of these retained bytes.

PROVENANCE.json records exact upstream commits/URLs, measured hashes and scopes.
Upstream text is unchanged. Compiler/build scripts used for private evidence
are not included here. No local MIT license applies to upstream dependencies.

This is a bounded review of the selected two tools, not legal certification or
publication/gameplay approval. It resolves the identified protobuf/PCollections
notice omission; final release content and its separate legal holds still need
inspection and explicit publication approval. Measured binary hashes are not
independently authenticated signatures.

Original scoped explanation: Materie with AI assistance, 2026-12-01.
