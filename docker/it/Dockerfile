# The build, with libvips, for the tests that need it (*IT): `docker compose run --rm it`.
# Nothing native is installed on the host; vips-ffm does the same in its own docker_tests (Ubuntu 24.04, libvips42).
FROM maven:3.9-eclipse-temurin-25-noble

# libvips42 alone (no recommends) can't encode AVIF or HEIF: add libheif's encoder plugins
RUN apt-get update \
 && apt-get install --no-install-recommends --yes libvips42 libheif-plugin-aomenc libheif-plugin-x265 \
 && rm -rf /var/lib/apt/lists/*

# fails the image build if libvips is not loadable
RUN ldconfig -p | grep -q 'libvips\.so\.42'

WORKDIR /workspace
