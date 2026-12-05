FROM ubuntu:latest
LABEL authors="user3"

ENTRYPOINT ["top", "-b"]