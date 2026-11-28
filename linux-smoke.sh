#!/bin/bash
# اختبار تشغيل: يقلع النظام على خادم GitHub بالنواة التي بنيناها ويجرّب أشياء حقيقية
set -x
sudo apt-get update -qq
sudo apt-get install -y -qq qemu-system-arm

mkdir -p shared-test
echo hello > shared-test/hello.txt

{
  sleep 45
  echo 'uname -a'
  sleep 2
  echo 'cat /etc/alpine-release'
  sleep 2
  echo 'cat /mnt/shared/hello.txt | grep -q hello && echo "SHARED_$((1+1))_OK"'
  sleep 3
  echo 'apk update && apk add nano && nano --version | head -n1 && echo "APK_$((1+1))_OK"'
  sleep 90
  echo 'poweroff'
  sleep 5
} | timeout 360 qemu-system-arm -M virt -cpu cortex-a15 -m 512 -nographic \
  -kernel out/vmlinuz \
  -append "console=ttyAMA0 root=/dev/vda rootfstype=ext4 rw" \
  -drive file=out/rootfs.img,format=raw,if=none,id=hd0 -device virtio-blk-device,drive=hd0 \
  -netdev user,id=n0 -device virtio-net-device,netdev=n0 \
  -fsdev local,id=fs0,path=shared-test,security_model=none -device virtio-9p-device,fsdev=fs0,mount_tag=shared \
  | tee out/boot.log

echo "================ نتيجة الاختبار ================"
grep -q "NANOOS_BOOT_OK" out/boot.log && echo "النظام أقلع بالنواة الجديدة" || echo "فشل الإقلاع"
grep -q "SHARED_2_OK" out/boot.log && echo "المجلد المشترك يعمل" || echo "فشل المجلد المشترك"
grep -q "APK_2_OK" out/boot.log && echo "تثبيت البرامج يعمل" || echo "فشل تثبيت البرنامج"
grep -q "NANOOS_BOOT_OK" out/boot.log && grep -q "APK_2_OK" out/boot.log
