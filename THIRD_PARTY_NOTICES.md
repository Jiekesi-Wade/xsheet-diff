# Third-party notices for XSheet Diff 1.0.3

The worker ships the following unmodified Maven Central artifacts. Each link
points to the POM for the pinned version. See dependencies.lock for SHA-256
digests. The project license covers original XSheet Diff code. Third-party
code retains its own terms.

| Artifact | Version | Primary license | Included notices |
| --- | --- | --- | --- |
| [commons-codec](https://repo.maven.apache.org/maven2/commons-codec/commons-codec/1.18.0/commons-codec-1.18.0.pom) | 1.18.0 | Apache-2.0 | META-INF/LICENSE.txt, META-INF/NOTICE.txt |
| [commons-collections4](https://repo.maven.apache.org/maven2/org/apache/commons/commons-collections4/4.4/commons-collections4-4.4.pom) | 4.4 | Apache-2.0 | META-INF/LICENSE.txt, META-INF/NOTICE.txt |
| [commons-compress](https://repo.maven.apache.org/maven2/org/apache/commons/commons-compress/1.27.1/commons-compress-1.27.1.pom) | 1.27.1 | Apache-2.0 | META-INF/LICENSE.txt, META-INF/NOTICE.txt |
| [commons-io](https://repo.maven.apache.org/maven2/commons-io/commons-io/2.18.0/commons-io-2.18.0.pom) | 2.18.0 | Apache-2.0 | META-INF/LICENSE.txt, META-INF/NOTICE.txt |
| [commons-math3](https://repo.maven.apache.org/maven2/org/apache/commons/commons-math3/3.6.1/commons-math3-3.6.1.pom) | 3.6.1 | Apache-2.0 | META-INF/LICENSE.txt, META-INF/NOTICE.txt |
| [curvesapi](https://repo.maven.apache.org/maven2/com/github/virtuald/curvesapi/1.08/curvesapi-1.08.pom) | 1.08 | BSD-3-Clause and Apache-2.0 | See below |
| [log4j-api](https://repo.maven.apache.org/maven2/org/apache/logging/log4j/log4j-api/2.24.3/log4j-api-2.24.3.pom) | 2.24.3 | Apache-2.0 | META-INF/LICENSE, META-INF/NOTICE |
| [poi](https://repo.maven.apache.org/maven2/org/apache/poi/poi/5.4.1/poi-5.4.1.pom) | 5.4.1 | Apache-2.0 | META-INF/LICENSE, META-INF/NOTICE |
| [poi-ooxml](https://repo.maven.apache.org/maven2/org/apache/poi/poi-ooxml/5.4.1/poi-ooxml-5.4.1.pom) | 5.4.1 | Apache-2.0 | META-INF/LICENSE, META-INF/NOTICE |
| [poi-ooxml-lite](https://repo.maven.apache.org/maven2/org/apache/poi/poi-ooxml-lite/5.4.1/poi-ooxml-lite-5.4.1.pom) | 5.4.1 | Apache-2.0 | META-INF/LICENSE, META-INF/NOTICE |
| [SparseBitSet](https://repo.maven.apache.org/maven2/com/zaxxer/SparseBitSet/1.3/SparseBitSet-1.3.pom) | 1.3 | Apache-2.0 | Root LICENSE and NOTICE |
| [xmlbeans](https://repo.maven.apache.org/maven2/org/apache/xmlbeans/xmlbeans/5.3.0/xmlbeans-5.3.0.pom) | 5.3.0 | Apache-2.0 | META-INF/LICENSE.txt, META-INF/NOTICE.txt |

## Additional terms

- [CurvesAPI](https://github.com/virtuald/curvesapi) includes Graph Builder code
  under the [BSD 3-Clause license](licenses/curvesapi-BSD-3-Clause.txt).
  Its com.graphbuilder.org.apache.harmony.awt.gl.Crossing class comes from
  Apache Harmony under Apache-2.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
- [SparseBitSet](https://github.com/brettwooldridge/SparseBitSet) declares
  Apache-2.0 in its POM. Source credits are reproduced in NOTICE.
- Retain the complete META-INF license and notice texts inside the JARs,
  including additional component terms in Commons Math, POI and XMLBeans.
  This table summarizes the top-level licenses only.

The IDE SDK, JDK, PowerShell and Plugin Verifier are not bundled.
