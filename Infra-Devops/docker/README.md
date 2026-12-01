# Requirement 7 – Docker deployment

Nginx deployed as a container with Docker 29.1.3 (Ubuntu `docker.io` package) on server01.

## Commands

```bash
sudo apt -o Acquire::ForceIPv4=true install -y docker.io
sudo docker --version
sudo systemctl is-active docker
sudo docker run -d --name nginx -p 8080:80 nginx
```

All docker commands are run with `sudo`. `adminuser` is not in the `docker` group, because that group is equivalent to root access.

## Validation

```bash
sudo docker ps
curl -I http://localhost:8080
sudo docker logs nginx | tail -n 8
sudo docker inspect -f '{{.HostConfig.RestartPolicy.Name}}' nginx
```

![Docker validation](docker_validation.png)

`docker ps` shows the container `nginx` running with `0.0.0.0:8080->80/tcp`. `curl` returns `HTTP/1.1 200 OK` from the Nginx inside the container (1.31.10; the host Nginx is 1.28.3). The logs show the start-up messages and the request made by `curl`. The default restart policy is `no`.

## Concepts

| Concept | In this deployment |
|---|---|
| **Image** | A read-only template made of layers that holds the application and its files. The `nginx:latest` image was pulled from Docker Hub by the first `docker run`. `docker images` lists local images. |
| **Container** | A running instance of an image, isolated from the host with its own filesystem and processes. Here it is named `nginx`. `docker ps` lists running containers, `docker ps -a` lists all. Removing a container (`docker rm`) does not delete the image. |
| **Port mapping** | `-p 8080:80` maps host port 8080 to container port 80, so `http://192.168.1.13:8080` reaches the Nginx in the container. Without a mapping, container ports are not reachable from outside. The host Nginx keeps port 80. |
| **Logs** | Docker captures the container's standard output and error. `docker logs nginx` shows them; `-f` follows live and `--tail` limits the lines. |
| **Restart policies** | `no` (default, never restart), `on-failure[:max]` (restart only after a non-zero exit), `always` (always restart, including after a reboot), `unless-stopped` (like `always`, but not if an administrator stopped it manually). |

## Restart policy demonstration

```bash
sudo docker update --restart unless-stopped nginx
sudo docker inspect -f 'Restart policy: {{.HostConfig.RestartPolicy.Name}}' nginx
```

![Restart policy](docker_restart_policy.png)

The container now comes back after a crash or a server reboot, unless an administrator stopped it on purpose. The same policy can be set at creation time with `--restart unless-stopped`.

## Security note

Docker adds its own iptables rules for published ports, and these are processed before UFW's rules. Port 8080 is therefore not controlled by the UFW allow list (22, 80, 443). To keep the container reachable only from the server itself, publish it with `-p 127.0.0.1:8080:80`.
