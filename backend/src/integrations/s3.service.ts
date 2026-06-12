export const uploadToS3 = async (file: any): Promise<string> => {
  // Simulador de subida a S3
  // Aquí se usaría AWS SDK (S3Client, PutObjectCommand)
  // return `s3://${process.env.AWS_S3_BUCKET}/${fileName}`
  const fileName = `${Date.now()}-${file.originalname}`;
  return `https://dummy-s3-bucket.s3.amazonaws.com/${fileName}`;
};
