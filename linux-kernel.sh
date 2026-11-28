#!/bin/bash
# يبني نواة لينكس حقيقية قديمة (سلسلة 5.15 LTS) لمعالج ARM 32 بت من المصدر الرسمي kernel.org
# لتغيير الإصدار غيّر السطر التالي (مثلاً 5.10)
SERIES="5.15"

set -eux
sudo apt-get update -qq
sudo apt-get install -y -qq gcc-arm-linux-gnueabihf make bc flex bison libssl-dev libelf-dev xz-utils curl

BASE="https://cdn.kernel.org/pub/linux/kernel/v5.x"
FILE=$(curl -fsSL "$BASE/" | grep -o "linux-${SERIES}\.[0-9]*\.tar\.xz" | sort -uV | tail -n 1)
echo "Using kernel source: $FILE"
curl -fsSL -O "$BASE/$FILE"
tar xf "$FILE"
cd "${FILE%.tar.xz}"

export ARCH=arm
export CROSS_COMPILE=arm-linux-gnueabihf-

make multi_v7_defconfig

# تفعيل ما يحتاجه النظام مباشرة داخل النواة (بدون وحدات خارجية)
./scripts/config \
  -e VIRTIO -e VIRTIO_MENU -e VIRTIO_MMIO -e VIRTIO_BLK -e VIRTIO_NET -e VIRTIO_INPUT \
  -e VIRTIO_CONSOLE -e HW_RANDOM -e HW_RANDOM_VIRTIO \
  -e BLOCK -e EXT4_FS -e TMPFS -e DEVTMPFS -e DEVTMPFS_MOUNT -e PROC_FS -e SYSFS \
  -e NET -e INET -e NETDEVICES \
  -e NET_9P -e NET_9P_VIRTIO -e 9P_FS -e 9P_FS_POSIX_ACL \
  -e DRM -e DRM_VIRTIO_GPU -e DRM_FBDEV_EMULATION -e FB -e VT -e VT_CONSOLE -e FRAMEBUFFER_CONSOLE \
  -e INPUT -e INPUT_EVDEV -e INPUT_KEYBOARD -e INPUT_MOUSE \
  -e SERIAL_AMBA_PL011 -e SERIAL_AMBA_PL011_CONSOLE -e RTC_DRV_PL031 -e ARCH_VIRT

make olddefconfig
grep -E 'CONFIG_(ARCH_VIRT|VIRTIO_MMIO|VIRTIO_BLK|VIRTIO_NET|EXT4_FS|9P_FS|NET_9P_VIRTIO|DRM_VIRTIO_GPU|SERIAL_AMBA_PL011_CONSOLE)=' .config || true

make -j"$(nproc)" zImage

mkdir -p ../out
cp arch/arm/boot/zImage ../out/vmlinuz
cp .config ../out/kernel.config
echo "${FILE%.tar.xz}" > ../out/kernel-version.txt
ls -la ../out
